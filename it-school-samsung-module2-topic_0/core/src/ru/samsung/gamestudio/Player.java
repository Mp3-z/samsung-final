package ru.samsung.gamestudio;

import com.badlogic.gdx.math.MathUtils;

public class Player {

    public static final float WIDTH = 36f;
    public static final float HEIGHT = 40f;
    public static final float JUMP_VELOCITY = 620f;
    public static final float GRAVITY = -1500f;
    public static final float MOVE_SPEED = 320f;

    public float x;
    public float y;
    public final float width = WIDTH;
    public final float height = HEIGHT;
    public float velocityX;
    public float velocityY;
    public boolean facingRight = true;

    public Player(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public void jump() {
        velocityY = JUMP_VELOCITY;
    }

    public void update(float delta, float worldWidth) {
        velocityY += GRAVITY * delta;
        x += velocityX * delta;
        y += velocityY * delta;

        if (x < -width * 0.5f) {
            x = worldWidth - width * 0.5f;
        } else if (x > worldWidth - width * 0.5f) {
            x = -width * 0.5f;
        }

        if (velocityX > 5f) {
            facingRight = true;
        } else if (velocityX < -5f) {
            facingRight = false;
        }
    }

    public void clampVelocityX() {
        velocityX = MathUtils.clamp(velocityX, -MOVE_SPEED, MOVE_SPEED);
    }
}
