package entities;

import core.*;
import items.*;
import world.*;

import java.awt.*;
import java.util.*;
import java.util.List;

public class Player {

    private int h, x, y, speed, yVelocity, jumpStrength;
    private final int w, gravity, normalSpeed, crouchSpeed, normalH, crouchH, blockRange, normalJumpStrength, crouchJumpStrength;
    private boolean isMovingLeft, isMovingRight, isJumping, isCrouching, uncrouchBlocked;

    private final Rectangle hitBox;

    private final Inventory inventory;
    private final World world;

    private final Set<Tool> activeTools;

    public Player(World world) {
        // Constants
        w = 25;
        gravity = 10;
        normalSpeed = 6;
        crouchSpeed = 3;
        normalH = 75;
        crouchH = 50;
        blockRange = 10;
        normalJumpStrength = 25;
        crouchJumpStrength = 18;

        int spawnRow = World.ROWS - 12;
        int spawnCol = World.COLS / 2;

        // Variables
        h = normalH;
        x = spawnCol * Block.SIZE;
        y = spawnRow * Block.SIZE;
        speed = normalSpeed;
        yVelocity = 0;
        jumpStrength = normalJumpStrength;
        uncrouchBlocked = false;

        hitBox = new Rectangle(x, y, w, h);
        this.world = world;
        activeTools = new HashSet<>();
        inventory = new Inventory();
        this.inventory.setOnInventoryChanged(this::removeOldTools);
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getWidth() {
        return w;
    }

    public int getHeight() {
        return h;
    }

    public Inventory getInventory() {
        return inventory;
    }

    public World getWorld() {
        return world;
    }

    public void update() {

        if (isCrouching) {
            h = crouchH;
            speed = crouchSpeed;
            jumpStrength = crouchJumpStrength;
        }
        else {
            h = normalH;
            speed = normalSpeed;
            jumpStrength = normalJumpStrength;
        }

        // Update hitbox
        hitBox.setBounds(x, y, w, h);

        if (uncrouchBlocked && !getBlockedDirections(true).contains(Direction.UP)) {
            uncrouchBlocked = false;
            isCrouching = false;
            y -= Block.SIZE;
        }

        Set<Direction> blockedDirs = getBlockedDirections(false);

        if (!onBlock()) {
            y += gravity;
        }

        if (isJumping) {
            // Slow down as you approach the top of the jump
            y -= yVelocity;
            yVelocity--;

            if (yVelocity < 0 || getBlockedDirections(true).contains(Direction.UP)) {
                yVelocity = 0;
            }
        }

        if (y + h > GamePanel.HEIGHT) {
            y = GamePanel.HEIGHT - h;
            yVelocity = 0;
            isJumping = false;
        }

        if (onBlock()) {
            isJumping = false;
            // Snap to block
            y = Math.round((float) y / Block.SIZE) * Block.SIZE;
        }

        if (isMovingLeft) {
            if (blockedDirs.contains(Direction.LEFT)) {
                // Snap to as far the player can go
                x = Math.round((float) x / Block.SIZE) * Block.SIZE;
            }
            else {
                x -= speed;

                if (x <= 0) {
                    x = 0;
                }
            }
        }

        if (isMovingRight) {
            if (blockedDirs.contains(Direction.RIGHT)) {
                x = Math.round((float) x / Block.SIZE) * Block.SIZE;
            }
            else {
                x += speed;

                if (x + w >= GamePanel.WIDTH) {
                    x = GamePanel.WIDTH - w;
                }
            }
        }

        hitBox.setBounds(x, y, w, h);
    }

    /**
     * Check if the player is intersecting any blocks in the immediate vicinity of the player
     * @return A list of directions the player can't move in, if the player's hitbox is intersecting any block hotbox within the area
     */
    private Set<Direction> getBlockedDirections(boolean checkJump) {

        Set<Direction> directions = new HashSet<>();

        int tilePadding = 2;
        int startRow = y / Block.SIZE - tilePadding;
        int endRow = (y + h) / Block.SIZE + tilePadding;
        int startCol = x / Block.SIZE - tilePadding;
        int endCol = (x + w) / Block.SIZE + tilePadding;

        for (int r = startRow; r <= endRow; r++) {
            for (int c = startCol; c <= endCol; c++) {

                if (r >= World.ROWS || r < 0 || c >= World.COLS || c < 0) continue;

                Block block = world.getBlockAt(r, c);

                if (block.getItemType() == BlockType.AIR) continue;

                if (isMovingLeft && !directions.contains(Direction.LEFT)) {
                    Rectangle leftBox = new Rectangle(hitBox);
                    leftBox.x -= speed;
                    if (leftBox.intersects(block.getHitbox()) && leftBox.x < block.getHitbox().x + Block.SIZE) {
                        directions.add(Direction.LEFT);
                    }
                }

                if (isMovingRight && !directions.contains(Direction.RIGHT)) {
                    Rectangle rightBox = new Rectangle(hitBox);
                    rightBox.x += speed;
                    if (rightBox.intersects(block.getHitbox()) && rightBox.x + w > block.getHitbox().x) {
                        directions.add(Direction.RIGHT);
                    }
                }

                if (checkJump && !directions.contains(Direction.UP)) {
                    Rectangle jumpBox = new Rectangle(hitBox);
                    jumpBox.y -= jumpStrength;
                    if (jumpBox.intersects(block.getHitbox()) && jumpBox.y < block.getHitbox().y + Block.SIZE) {
                        directions.add(Direction.UP);
                    }
                }
            }
        }

        // If all directions are blocked, allow the player to get unstuck
        if (directions.contains(Direction.LEFT) && directions.contains(Direction.RIGHT)
        && directions.contains(Direction.UP)) {
            directions.clear();
        }

        return directions;
    }

    private boolean onBlock() {

        int row = (y + h) / Block.SIZE;
        int startCol = x / Block.SIZE;
        int endCol = (x + w) / Block.SIZE;

        for (int col = startCol; col <= endCol; col++) {

            Point bounds = World.fitToBounds(row, col);
            Block block = world.getBlockAt((int) bounds.getX(), (int) bounds.getY());

            if (block.getItemType() == BlockType.AIR) continue;

            Rectangle nextHitBox = new Rectangle(hitBox);

            nextHitBox.y += gravity;

            if (nextHitBox.intersects(block.getHitbox())) {
                return true;
            }
        }

        return false;
    }

    public void moveLeft(boolean moveLeft) {
        isMovingLeft = moveLeft;
    }

    public void moveRight(boolean moveRight) {
        isMovingRight = moveRight;
    }

    public void setCrouching(boolean isCrouching) {
        if (this.isCrouching && getBlockedDirections(true).contains(Direction.UP)) {
            uncrouchBlocked = true;
            if (isCrouching) {
                uncrouchBlocked = false;
                this.isCrouching = true;
            }
            return;
        }

        this.isCrouching = isCrouching;

        if (isCrouching) {
            y += normalH - crouchH;
        }
        else {
            y -= normalH - crouchH;
        }
    }

    public void jump() {
        if (isJumping || getBlockedDirections(true).contains(Direction.UP)) return;

        yVelocity = jumpStrength;
        isJumping = true;
    }

    public void breakBlockAt(int row, int col) {
        Block block = world.getBlockAt(row, col);

        if (block == null || block.getItemType() == BlockType.AIR || !isInPlayerRange(row, col)) {
            return;
        }
        // Check that the selected item isn't a tool
        ItemStack selectedItemStack = inventory.getItemStack();
        if (selectedItemStack != null && selectedItemStack.getItemType() instanceof ToolType) return;

        world.setBlockAt(BlockType.AIR, row, col);
    }

    public void placeBlockAt(int row, int col) {
        ItemStack itemStack = inventory.getItemStack();
        Block currentBlock = world.getBlockAt(row, col);

        if (itemStack == null || itemStack.getItemType() == BlockType.AIR ||
                currentBlock.getItemType() != BlockType.AIR || !isInPlayerRange(row, col)) return;

        if (hitBox.intersects(currentBlock.getHitbox())) return;
        if (!itemStack.reduceStack()) return;

        world.setBlockAt((BlockType) itemStack.getItemType(), row, col);

        inventory.clearEmptyStacks();
    }

    public boolean isInPlayerRange(int row, int col) {

        int playerRow = (y + h / 2) / Block.SIZE;
        int playerCol = (x + w / 2) / Block.SIZE;

        for (int r = playerRow - blockRange; r <= playerRow + blockRange; r++) {
            for (int c = playerCol - blockRange; c <= playerCol + blockRange; c++) {

                if (r < 0 || r >= World.ROWS || c < 0 || c >= World.COLS) {
                    continue;
                }

                int distance = Math.abs(playerRow - r) + Math.abs(playerCol - c);

                if (distance <= blockRange && row == r && col == c) {
                    return true;
                }

            }
        }

        return false;
    }

    public void useThrowableAt(int x, int y) {
        if (x > GamePanel.WIDTH || x < 0 || y > GamePanel.HEIGHT || y < 0) return;

        Point point = World.fitToBounds(y / Block.SIZE, x / Block.SIZE);

        int row = (int) point.getX();
        int col = (int) point.getY();

        ItemStack itemStack = inventory.getItemStack();
        Block currentBlock = world.getBlockAt(row, col);

        if (itemStack == null || currentBlock.getItemType() != BlockType.AIR || !isInPlayerRange(row, col) ||
                !(itemStack.getItemType() instanceof ThrowableType)) return;

        if (!itemStack.reduceStack()) return;

        Direction direction = GamePanel.direction;

        Throwable throwable = ((ThrowableType) itemStack.getItemType()).createThrowable(world, direction, x, y);

        world.addActiveThrowable(throwable);

        inventory.clearEmptyStacks();
    }

    public void useTool(ToolType toolType, int row, int col) {

        Tool targetTool = null;

        for (Tool tool : activeTools) {
            if (tool.getItemType() == toolType) {
                targetTool = tool;
                break;
            }
        }

        // If the tool isn't in the active toolset, create a new tool and add it to the set
        if (targetTool == null) {
            targetTool = toolType.createTool(this);
            if (targetTool == null) return;
            activeTools.add(targetTool);
        }

        targetTool.useTool(row, col);
    }

    public void removeOldTools() {
        Set<ToolType> currentTools = new HashSet<>();

        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
            ItemStack stack = inventory.getItemStack(i);
            if (stack != null && stack.getItemType() instanceof ToolType toolType) {
                currentTools.add(toolType);
            }
        }

        activeTools.removeIf(tool -> !currentTools.contains(tool.getItemType()));
    }
}
