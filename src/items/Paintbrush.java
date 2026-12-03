package items;

import entities.*;
import world.*;

import java.awt.*;

public class Paintbrush extends Tool {

    public static BlockType selectedBlockType = BlockType.CONCRETE;
    private final Player player;

    public Paintbrush(Player player) {
        super(ToolType.PAINTBRUSH);
        this.player = player;
    }

    @Override
    public void useTool(int row, int col) {
        Point point = World.fitToBounds(row, col);
        int r = (int) point.getX();
        int c = (int) point.getY();

        if (player.isInPlayerRange(r, c)) {
            player.getWorld().setBlockAt(selectedBlockType, r, c);
        }
    }
}
