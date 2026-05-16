package ru.samsung.gamestudio;

import com.badlogic.gdx.math.MathUtils;

public class Platform {

    public enum Type {
        NORMAL,
        MOVING,
        BREAKABLE
    }

    public float x;
    public float y;
    public final float width;
    public final float height;
    public final Type type;

    private float moveSpeed;
    private float moveDirection = 1f;
    private boolean broken;

    public Platform(float x, float y, float width, float height, Type type) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.type = type;
        if (type == Type.MOVING) {
            moveSpeed = MathUtils.random(80f, 140f);
            moveDirection = MathUtils.randomSign();
        }
    }

    public boolean isBroken() {
        return broken;
    }

    public void breakPlatform() {
        broken = true;
    }

    public void update(float delta, float worldWidth) {
        if (type != Type.MOVING || broken) {
            return;
        }
        x += moveSpeed * moveDirection * delta;
        if (x < 0) {
            x = 0;
            moveDirection = 1f;
        } else if (x + width > worldWidth) {
            x = worldWidth - width;
            moveDirection = -1f;
        }
    }

    public boolean collidesWith(Player player) {
        if (broken || player.velocityY > 0) {
            return false;
        }
        float playerBottom = player.y;
        float platformTop = y + height;
        if (Math.abs(playerBottom - platformTop) > 18f) {
            return false;
        }
        float playerCenter = player.x + player.width * 0.5f;
        return playerCenter > x + 4f && playerCenter < x + width - 4f;
    }
}
