package items;

import entities.Player;
import world.*;

public class InfoTool extends Tool {

    private final World world;

    public InfoTool(Player player) {
        super(ToolType.INFO_TOOL);
        this.world = player.getWorld();
    }

    @Override
    public void useTool(int row, int col) {
        World.infoBlockType = world.getBlockAt(row, col).getItemType();
    }

}
