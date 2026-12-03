package entities;

import items.*;
import world.*;

import java.awt.*;

public abstract class Throwable implements Item {

    private static final int GRAVITY = 1;
    static final int SIZE = Item.SIZE;

    private final ThrowableType throwableType;
    double x, y;
    boolean isFalling, stopped, isActive;

    private double xVelocity, yVelocity;

    final World world;
    final Rectangle hitbox;
    final Direction dir;

    public Throwable(ThrowableType throwableType, int x, int y, Direction direction, World world) {
        this.throwableType = throwableType;
        this.x = x;
        this.y = y;
        this.world = world;
        dir = direction;
        if (dir != null && dir == Direction.LEFT) {
            xVelocity = -10;
        }
        else {
            xVelocity = 10;
        }
        yVelocity = 1;
        hitbox = new Rectangle(x, y, SIZE, SIZE);
        isFalling = true;
        isActive = true;
        stopped = false;
    }

    @Override
    public ThrowableType getItemType() {
        return throwableType;
    }

    public int getX() {
        return (int) Math.round(x);
    }

    public int getY() {
        return (int) Math.round(y);
    }

    public boolean isActive() {
        return isActive;
    }

    public void update() {
        updatePosition();
        updateState();
    }

    public void updatePosition() {
        double restitution = 0.4;
        double groundFriction = 0.6;
        double airDrag = 0.9;

        if (!stopped) {
            yVelocity += GRAVITY;
            if (isFalling) {
                xVelocity *= airDrag;
                yVelocity *= airDrag;
            } else {
                xVelocity *= groundFriction;
                if (yVelocity > 0.5) {
                    yVelocity = -yVelocity * restitution;
                    isFalling = true;
                }
                else {
                    yVelocity = 0;
                    if (Math.abs(xVelocity) < 0.05) {
                        xVelocity = 0;
                        stopped = true;
                    }
                }
            }
        }

        if (!stopped) {
            x += xVelocity;
            y += yVelocity;
        }

        checkFloorCollision();
        checkSideCollision();

        if (stopped && isFalling) {
            stopped = false;
        }
    }

    void checkFloorCollision() {
        hitbox.setBounds(getX(), getY(), SIZE, SIZE);

        int targetRow = (getY() + SIZE) / Block.SIZE;
        int col = (getX() + SIZE / 2) / Block.SIZE;

        boolean grounded = false;

        for (int c = col - 1; c <= col + 1; c++) {
            Block targetBlock = world.getBlockAt(targetRow, c);
            if (targetBlock == null || targetBlock.getItemType() == BlockType.AIR) {
                continue;
            }

            if (hitbox.intersects(targetBlock.getHitbox())) {
                grounded = true;
                y = World.snapToGrid(getY() + SIZE / 2);
                if (yVelocity > 0) {
                    yVelocity = 0;
                }
                break;
            }
        }

        isFalling = !grounded;
    }

    void checkSideCollision() {
        hitbox.setBounds(getX(), getY(), SIZE, SIZE);

        int row = (getY() + SIZE / 2) / Block.SIZE;
        int col = (getX() + SIZE / 2) / Block.SIZE;

        for (int r = row; r < row + 1; r++) {
            for (int c = col - 2; c < col + 2; c++) {
                Block targetBlock = world.getBlockAt(r, c);

                if (targetBlock == null) continue;

                if (hitbox.intersects(targetBlock.getHitbox()) && targetBlock.getItemType() != BlockType.AIR) {
                    xVelocity = 0;
                    // Snap x to grid
                    x = World.snapToGrid(getX() + SIZE / 2);
                    break;
                }
            }
        }
    }

    abstract void updateState();
}
