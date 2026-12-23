package io.github._3b5alek.cars_3b5alek.client.money;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.client.fuel.Gauges;
import io.github._3b5alek.cars_3b5alek.client.garage.CarPicture;
import io.github._3b5alek.cars_3b5alek.garage.CarPartKind;
import io.github._3b5alek.cars_3b5alek.money.Coins;
import io.github._3b5alek.cars_3b5alek.money.DealerMenu;
import io.github._3b5alek.cars_3b5alek.money.DealerStatePayload;
import io.github._3b5alek.cars_3b5alek.money.Job;
import io.github._3b5alek.cars_3b5alek.money.JobBoard;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import io.github._3b5alek.cars_3b5alek.vehicle.CarExtras;
import io.github._3b5alek.cars_3b5alek.vehicle.CarItem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * The dealer's three pages: what is for sale and what the dealer would take, each as a list with prices and the
 * picked thing beside it, and the job board.
 */
public class DealerScreen extends AbstractContainerScreen<DealerMenu> {
    private static final int WIDTH = 238;
    private static final int HEIGHT = 198;
    private static final int LIST_X = 8;
    private static final int LIST_Y = 26;
    private static final int LIST_WIDTH = 126;
    private static final int ROW = 21;
    private static final int ROWS = 4;
    private static final int JOB = 28;
    /** Vehicles shorter than this, in sixteenths of a block, are drawn no larger than one this long. */
    private static final int SHORTEST = 52;
    private static final int GREY = 0xFF404040;
    private static final int BLUE = 0xFF1A1A6A;
    private static final int RED = 0xFF8A1A1A;

    private enum Page {
        BUY, SELL, JOBS
    }

    /** One line of a list: the thing, its price, and the button number that buys or sells it. */
    private record Line(ItemStack stack, int price, int button) {
    }

    private Page page = Page.BUY;
    private final List<Line> sale = new ArrayList<>();
    private List<Line> lines = List.of();
    /** The button number of the picked line, so that it stays picked when the list changes. */
    private int picked = -1;
    private int top;
    private boolean dragging;
    private final Button[] tabs = new Button[Page.values().length];
    private final Button[] jobs = new Button[JobBoard.OFFERS];
    private Button deal;

    public DealerScreen(DealerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
        for (CarBody body : CarBody.values()) {
            CarBuild build = CarBuild.basic(body);
            this.sale.add(new Line(CarItem.stack(build), menu.goods().car(build), DealerMenu.BUY_CAR + body.ordinal()));
        }
        this.sale.sort(Comparator.comparingInt(Line::price));
        // Whole cars first, then parts, and the many frames last.
        for (boolean frames : new boolean[] {false, true}) {
            for (CarPartKind kind : CarPartKind.values()) {
                if ((kind.slot == CarPartKind.Slot.FRAME) == frames) {
                    this.sale.add(new Line(new ItemStack(ModItems.part(kind)), menu.goods().part(kind),
                            DealerMenu.BUY_PART + kind.ordinal()));
                }
            }
        }
        this.sale.removeIf(line -> line.price <= 0);
    }

    private static Component text(String key, Object... values) {
        return Component.translatable("gui." + CarsMod.MODID + ".dealer." + key, values);
    }

    @Override
    protected void init() {
        super.init();
        for (Page tab : Page.values()) {
            this.tabs[tab.ordinal()] = this.addRenderableWidget(Button.builder(text(tab.name().toLowerCase(java.util.Locale.ROOT)),
                    button -> open(tab)).bounds(this.leftPos + 8 + tab.ordinal() * 38, this.topPos + 6, 36, 16).build());
        }
        this.deal = this.addRenderableWidget(Button.builder(Component.empty(), button -> deal())
                .bounds(this.leftPos + 145, this.topPos + 93, 86, 16).build());
        for (int i = 0; i < this.jobs.length; i++) {
            int row = i;
            this.jobs[i] = this.addRenderableWidget(Button.builder(Component.empty(), button -> job(row))
                    .bounds(this.leftPos + 194, this.topPos + LIST_Y + i * JOB + 6, 34, 16).build());
        }
        refresh();
    }

    private void open(Page wanted) {
        this.page = wanted;
        this.top = 0;
        this.picked = -1;
        refresh();
    }

    private void press(int id) {
        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
    }

    private void deal() {
        Line line = pickedLine();
        if (line != null) {
            press(this.page == Page.SELL && Minecraft.getInstance().hasShiftDown()
                    ? line.button - DealerMenu.SELL_ONE + DealerMenu.SELL_ALL : line.button);
        }
    }

    private void job(int row) {
        if (row < this.menu.jobs().size()) {
            DealerStatePayload.Row shown = this.menu.jobs().get(row);
            if (shown.state() == DealerStatePayload.State.OPEN) {
                press(DealerMenu.TAKE + shown.job().number());
            } else if (shown.state() == DealerStatePayload.State.MINE) {
                press(ready(shown.job()) ? DealerMenu.HAND_IN : DealerMenu.DROP);
            }
        }
    }

    private boolean ready(Job job) {
        return !job.isFuel() && JobBoard.carried(this.minecraft.player, job.item()) >= job.count();
    }

    private Line pickedLine() {
        return this.lines.stream().filter(line -> line.button == this.picked).findFirst().orElse(null);
    }

    /** What this player carries that the dealer takes, one line for each slot. */
    private List<Line> carried() {
        List<Line> found = new ArrayList<>();
        Inventory inventory = this.minecraft.player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            int coins = stack.isEmpty() ? 0 : this.menu.goods().offer(stack, 1);
            // A cheap part may be worth nothing alone but something in a stack.
            if (coins > 0 || !stack.isEmpty() && this.menu.goods().offer(stack, stack.getCount()) > 0) {
                found.add(new Line(stack, coins, DealerMenu.SELL_ONE + slot));
            }
        }
        return found;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refresh();
    }

    private void refresh() {
        this.lines = this.page == Page.BUY ? this.sale : this.page == Page.SELL ? carried() : List.of();
        this.top = Mth.clamp(this.top, 0, Math.max(0, this.lines.size() - ROWS));
        if (pickedLine() == null) {
            this.picked = this.lines.isEmpty() ? -1 : this.lines.getFirst().button;
        }
        for (Page tab : Page.values()) {
            this.tabs[tab.ordinal()].active = tab != this.page;
        }
        Line line = pickedLine();
        this.deal.visible = this.page != Page.JOBS;
        boolean all = this.page == Page.SELL && Minecraft.getInstance().hasShiftDown() && line != null && line.stack.getCount() > 1;
        int price = line == null ? 0 : all ? this.menu.goods().offer(line.stack, line.stack.getCount()) : line.price;
        this.deal.setMessage(line == null ? text(this.page == Page.SELL ? "sell" : "buy")
                : text(this.page == Page.BUY ? "buy_for" : all ? "sell_all_for" : "sell_for", price));
        this.deal.active = line != null && price > 0 && (this.page == Page.SELL
                || this.minecraft.player.hasInfiniteMaterials() || Coins.count(this.minecraft.player) >= price);
        List<DealerStatePayload.Row> rows = this.menu.jobs();
        boolean busy = rows.stream().anyMatch(row -> row.state() == DealerStatePayload.State.MINE);
        for (int i = 0; i < this.jobs.length; i++) {
            this.jobs[i].visible = this.page == Page.JOBS && i < rows.size();
            if (this.jobs[i].visible) {
                DealerStatePayload.Row row = rows.get(i);
                this.jobs[i].active = row.state() == DealerStatePayload.State.MINE
                        || row.state() == DealerStatePayload.State.OPEN && !busy;
                this.jobs[i].setMessage(text(row.state() == DealerStatePayload.State.DONE ? "done"
                        : row.state() == DealerStatePayload.State.OPEN ? "take" : ready(row.job()) ? "hand_in" : "drop"));
            }
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        // The pages' buttons take the title's place, and the rows say what they are.
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        int x = this.leftPos;
        int y = this.topPos;
        Gauges.panel(graphics, x, y, WIDTH, HEIGHT);
        Gauges.slots(graphics, x, y, this.menu.slots);
        graphics.fakeItem(new ItemStack(ModItems.COIN.get()), x + 178, y + 6);
        graphics.text(this.font, String.valueOf(Coins.count(this.minecraft.player)), x + 197, y + 10, GREY, false);
        if (this.page == Page.JOBS) {
            jobs(graphics, x, y);
        } else {
            list(graphics, x + LIST_X, y + LIST_Y);
            picture(graphics, x + 145, y + LIST_Y, x + 231, y + 89);
        }
    }

    private static void box(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int fill) {
        graphics.fill(x, y, x + width, y + height, 0xFF555555);
        graphics.fill(x + 1, y + 1, x + width, y + height, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, fill);
    }

    /** As much of a name as fits, with dots if it does not. */
    private String fit(Component name, int width) {
        String whole = name.getString();
        return this.font.width(whole) <= width ? whole
                : this.font.plainSubstrByWidth(whole, width - this.font.width("...")) + "...";
    }

    private void list(GuiGraphicsExtractor graphics, int x, int y) {
        for (int i = 0; i < ROWS && this.top + i < this.lines.size(); i++) {
            Line line = this.lines.get(this.top + i);
            int at = y + i * ROW;
            box(graphics, x, at, LIST_WIDTH, ROW - 1, line.button == this.picked ? 0xFFAAB2CD : 0xFFA0A0A0);
            graphics.fakeItem(line.stack, x + 3, at + 2);
            if (this.page == Page.SELL) {
                graphics.itemDecorations(this.font, line.stack, x + 3, at + 2);
            }
            String price = line.price == 0 ? "-" : String.valueOf(line.price);
            boolean dear = this.page == Page.BUY && !this.minecraft.player.hasInfiniteMaterials()
                    && Coins.count(this.minecraft.player) < line.price;
            graphics.text(this.font, price, x + LIST_WIDTH - 4 - this.font.width(price), at + 6, dear ? RED : BLUE, false);
            graphics.text(this.font, fit(line.stack.getHoverName(), LIST_WIDTH - 32 - this.font.width(price)), x + 23, at + 6,
                    GREY, false);
        }
        if (this.lines.isEmpty()) {
            int at = y + 4;
            for (var part : this.font.split(text(this.page == Page.SELL ? "nothing_to_sell" : "nothing_for_sale"), LIST_WIDTH - 4)) {
                graphics.text(this.font, part, x + 2, at, GREY, false);
                at += 10;
            }
        }
        int height = ROWS * ROW - 1;
        graphics.fill(x + LIST_WIDTH + 1, y, x + LIST_WIDTH + 7, y + height, 0xFF555555);
        graphics.fill(x + LIST_WIDTH + 2, y + 1, x + LIST_WIDTH + 6, y + height - 1, 0xFF787878);
        int over = this.lines.size() - ROWS;
        int knob = over <= 0 ? 0 : Math.round((height - 22) * (float) this.top / over);
        graphics.fill(x + LIST_WIDTH + 2, y + 1 + knob, x + LIST_WIDTH + 6, y + 21 + knob, over <= 0 ? 0xFF8C8C8C : 0xFFD2D2D2);
    }

    /** The picked car turning round, or the picked part, large. */
    private void picture(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1) {
        graphics.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, 0xFF555555);
        graphics.fill(x0, y0, x1, y1, 0xFF3A3C44);
        Line line = pickedLine();
        if (line == null) {
            return;
        }
        if (line.stack.is(ModItems.CAR.get())) {
            CarBuild build = CarItem.build(line.stack);
            CarExtras extras = CarItem.extras(line.stack);
            // Short ones are tall for their length, and must fit the window's height too.
            float scale = (x1 - x0) * 0.92F / (Math.max(build.body().length, SHORTEST) / 16.0F);
            graphics.submitPictureInPictureRenderState(new CarPicture(build, -1, extras.paint(), extras.plate(),
                    Util.getMillis() % 12000L * 0.03F, x0, y0, x1, y1, scale, graphics.peekScissorStack(),
                    new ScreenRectangle(x0, y0, x1 - x0, y1 - y0)));
        } else {
            graphics.pose().pushMatrix();
            graphics.pose().translate((x0 + x1) / 2.0F, (y0 + y1) / 2.0F);
            graphics.pose().scale(3, 3);
            graphics.fakeItem(line.stack, -8, -8);
            graphics.pose().popMatrix();
        }
    }

    private void jobs(GuiGraphicsExtractor graphics, int x, int y) {
        List<DealerStatePayload.Row> rows = this.menu.jobs();
        for (int i = 0; i < rows.size(); i++) {
            Job job = rows.get(i).job();
            boolean mine = rows.get(i).state() == DealerStatePayload.State.MINE;
            int at = y + LIST_Y + i * JOB;
            box(graphics, x + LIST_X, at, 222, JOB - 1, mine ? 0xFFAAB2CD : 0xFFA0A0A0);
            graphics.fakeItem(new ItemStack(job.item()), x + 12, at + 5);
            String pay = String.valueOf(job.pay());
            graphics.text(this.font, pay, x + 191 - this.font.width(pay), at + 10, BLUE, false);
            graphics.fakeItem(new ItemStack(ModItems.COIN.get()), x + 172 - this.font.width(pay), at + 5);
            int width = 137 - this.font.width(pay);
            Component what = job.isFuel() ? text("bring_fuel", job.count())
                    : text("bring", job.count(), new ItemStack(job.item()).getHoverName());
            graphics.text(this.font, fit(what, width), x + 33, at + 5, GREY, false);
            graphics.text(this.font, fit(where(job, mine), width), x + 33, at + 15, 0xFF545454, false);
        }
        if (rows.isEmpty()) {
            graphics.text(this.font, text("no_jobs"), x + 12, y + 32, GREY, false);
        }
    }

    /** Where to bring it, or once taken how far along it is. */
    private Component where(Job job, boolean mine) {
        if (!job.isFuel()) {
            return mine ? text("carrying", Math.min(job.count(), JobBoard.carried(this.minecraft.player, job.item())), job.count())
                    : text("to_desk");
        }
        if (job.buckets() > 0) {
            return text("unloaded", job.buckets(), job.count());
        }
        return direction(job.station().get());
    }

    /** "820 blocks north-east", from where the player is. */
    private Component direction(BlockPos to) {
        double dx = to.getX() + 0.5 - this.minecraft.player.getX();
        double dz = to.getZ() + 0.5 - this.minecraft.player.getZ();
        // 0 is south and it goes round clockwise, as the game's headings do.
        int eighth = Math.floorMod(Math.round((float) Math.toDegrees(Math.atan2(-dx, dz)) / 45), 8);
        String[] ways = {"south", "south_west", "west", "north_west", "north", "north_east", "east", "south_east"};
        return text("station", Math.round(Math.hypot(dx, dz) / 10) * 10, text("way." + ways[eighth]));
    }

    private boolean over(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= this.leftPos + x && mouseX < this.leftPos + x + width && mouseY >= this.topPos + y
                && mouseY < this.topPos + y + height;
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractTooltip(graphics, mouseX, mouseY);
        if (this.page != Page.JOBS && over(mouseX, mouseY, LIST_X, LIST_Y, LIST_WIDTH, ROWS * ROW)) {
            int index = this.top + (mouseY - this.topPos - LIST_Y) / ROW;
            if (index < this.lines.size()) {
                graphics.setTooltipForNextFrame(this.font, this.lines.get(index).stack, mouseX, mouseY);
            }
        } else if (this.page == Page.JOBS && over(mouseX, mouseY, LIST_X, LIST_Y, 180, this.menu.jobs().size() * JOB)) {
            Job job = this.menu.jobs().get((mouseY - this.topPos - LIST_Y) / JOB).job();
            graphics.setComponentTooltipForNextFrame(this.font, job.isFuel()
                    ? List.of(text("bring_fuel", job.count()), text("fuel.where", job.station().get().getX(), job.station().get().getZ()),
                            text("fuel.how"))
                    : List.of(text("bring", job.count(), new ItemStack(job.item()).getHoverName()), text("parts.how")), mouseX, mouseY);
        } else if (this.page == Page.SELL && over(mouseX, mouseY, 145, 93, 86, 16)) {
            graphics.setTooltipForNextFrame(this.font, text("sell.how"), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.page != Page.JOBS && over(event.x(), event.y(), LIST_X, LIST_Y, LIST_WIDTH, ROWS * ROW)) {
            int index = this.top + (int) (event.y() - this.topPos - LIST_Y) / ROW;
            if (index < this.lines.size()) {
                this.picked = this.lines.get(index).button;
                refresh();
                return true;
            }
        }
        this.dragging = this.page != Page.JOBS && over(event.x(), event.y(), LIST_X + LIST_WIDTH, LIST_Y, 8, ROWS * ROW);
        if (this.dragging) {
            scrollTo(event.y());
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void scrollTo(double mouseY) {
        double along = (mouseY - this.topPos - LIST_Y - 10) / (ROWS * ROW - 23.0);
        this.top = Mth.clamp((int) Math.round(along * (this.lines.size() - ROWS)), 0, Math.max(0, this.lines.size() - ROWS));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (this.dragging) {
            scrollTo(event.y());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.dragging = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (super.mouseScrolled(x, y, scrollX, scrollY)) {
            return true;
        }
        this.top = Mth.clamp(this.top - (int) Math.signum(scrollY), 0, Math.max(0, this.lines.size() - ROWS));
        return true;
    }
}
