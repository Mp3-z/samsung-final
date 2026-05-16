package ru.samsung.gamestudio;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

public class MyGdxGame extends ApplicationAdapter {

    public static final float WORLD_WIDTH = 480f;
    public static final float WORLD_HEIGHT = 800f;
    private static final float PLATFORM_WIDTH = 88f;
    private static final float PLATFORM_HEIGHT = 18f;
    private static final float SCROLL_TARGET_Y = WORLD_HEIGHT * 0.55f;
    private static final float MIN_PLATFORM_GAP = 70f;
    private static final float MAX_PLATFORM_GAP = 130f;

    private OrthographicCamera camera;
    private FitViewport viewport;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch batch;
    private BitmapFont font;
    private GlyphLayout layout;

    private Player player;
    private final Array<Platform> platforms = new Array<>();
    private float highestPlatformY;
    private int score;
    private int bestScore;
    private boolean gameOver;
    private float inputDirection;
    private final Vector2 touchPoint = new Vector2();

    @Override
    public void create() {
        camera = new OrthographicCamera();
        viewport = new FitViewport(WORLD_WIDTH, WORLD_HEIGHT, camera);
        camera.setToOrtho(false, WORLD_WIDTH, WORLD_HEIGHT);

        shapeRenderer = new ShapeRenderer();
        batch = new SpriteBatch();
        font = new BitmapFont();
        font.getData().setScale(1.1f);
        layout = new GlyphLayout();

        bestScore = Gdx.app.getPreferences("doodle_jump").getInteger("best", 0);
        resetGame();
    }

    private void resetGame() {
        platforms.clear();
        score = 0;
        gameOver = false;
        inputDirection = 0f;

        player = new Player(WORLD_WIDTH * 0.5f - Player.WIDTH * 0.5f, 120f);
        player.jump();

        Platform start = new Platform(
                WORLD_WIDTH * 0.5f - PLATFORM_WIDTH * 0.5f,
                60f,
                PLATFORM_WIDTH * 1.4f,
                PLATFORM_HEIGHT,
                Platform.Type.NORMAL
        );
        platforms.add(start);
        highestPlatformY = start.y;

        while (highestPlatformY < WORLD_HEIGHT + 200f) {
            spawnPlatformAbove();
        }
    }

    private void spawnPlatformAbove() {
        float gap = MathUtils.random(MIN_PLATFORM_GAP, MAX_PLATFORM_GAP);
        highestPlatformY += gap;
        float width = MathUtils.random(70f, PLATFORM_WIDTH);
        float x = MathUtils.random(8f, WORLD_WIDTH - width - 8f);
        Platform.Type type = pickPlatformType();
        platforms.add(new Platform(x, highestPlatformY, width, PLATFORM_HEIGHT, type));
    }

    private Platform.Type pickPlatformType() {
        if (score < 300) {
            return Platform.Type.NORMAL;
        }
        float roll = MathUtils.random();
        if (roll < 0.12f) {
            return Platform.Type.BREAKABLE;
        }
        if (roll < 0.32f) {
            return Platform.Type.MOVING;
        }
        return Platform.Type.NORMAL;
    }

    @Override
    public void render() {
        float delta = MathUtils.clamp(Gdx.graphics.getDeltaTime(), 0f, 0.033f);

        if (gameOver) {
            if (Gdx.input.justTouched() || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
                resetGame();
            }
        } else {
            handleInput();
            updateGame(delta);
        }

        ScreenUtils.clear(0.53f, 0.81f, 0.98f, 1f);
        viewport.apply();
        camera.update();

        shapeRenderer.setProjectionMatrix(camera.combined);
        drawWorld();

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        drawHud();
        batch.end();
    }

    private void handleInput() {
        inputDirection = 0f;
        boolean hasKeyboard = false;

        if (Gdx.input.isKeyPressed(Input.Keys.LEFT) || Gdx.input.isKeyPressed(Input.Keys.A)) {
            inputDirection -= 1f;
            hasKeyboard = true;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.RIGHT) || Gdx.input.isKeyPressed(Input.Keys.D)) {
            inputDirection += 1f;
            hasKeyboard = true;
        }

        if (Gdx.input.isTouched()) {
            touchPoint.set(Gdx.input.getX(), Gdx.input.getY());
            viewport.unproject(touchPoint);
            if (touchPoint.x < WORLD_WIDTH * 0.5f) {
                inputDirection -= 1f;
            } else {
                inputDirection += 1f;
            }
            return;
        }

        if (hasKeyboard) {
            return;
        }

        // На ПК LibGDX иногда «видит» акселерометр и отдаёт смещение вправо — используем только на Android.
        if (Gdx.app.getType() == Application.ApplicationType.Android
                && Gdx.input.isPeripheralAvailable(Input.Peripheral.Accelerometer)) {
            float tilt = Gdx.input.getAccelerometerX();
            if (Math.abs(tilt) > 1.5f) {
                inputDirection = MathUtils.clamp(tilt / 8f, -1f, 1f);
            }
        }
    }

    private void updateGame(float delta) {
        player.velocityX = inputDirection * Player.MOVE_SPEED;
        player.clampVelocityX();
        player.update(delta, WORLD_WIDTH);

        for (int i = platforms.size - 1; i >= 0; i--) {
            Platform platform = platforms.get(i);
            platform.update(delta, WORLD_WIDTH);
            if (platform.collidesWith(player)) {
                player.y = platform.y + platform.height;
                player.jump();
                if (platform.type == Platform.Type.BREAKABLE) {
                    platform.breakPlatform();
                }
            }
        }

        scrollWorld();
        cleanupPlatforms();
        refillPlatforms();

        if (player.y < -80f) {
            endGame();
        }
    }

    private void scrollWorld() {
        if (player.y <= SCROLL_TARGET_Y) {
            return;
        }
        float shift = player.y - SCROLL_TARGET_Y;
        player.y = SCROLL_TARGET_Y;
        score += (int) (shift * 0.12f);

        for (int i = 0; i < platforms.size; i++) {
            platforms.get(i).y -= shift;
        }
        highestPlatformY -= shift;
    }

    private void cleanupPlatforms() {
        for (int i = platforms.size - 1; i >= 0; i--) {
            Platform platform = platforms.get(i);
            if (platform.isBroken() || platform.y + platform.height < -40f) {
                platforms.removeIndex(i);
            }
        }
    }

    private void refillPlatforms() {
        while (highestPlatformY < WORLD_HEIGHT + 120f) {
            spawnPlatformAbove();
        }
    }

    private void endGame() {
        gameOver = true;
        if (score > bestScore) {
            bestScore = score;
            Gdx.app.getPreferences("doodle_jump").putInteger("best", bestScore).flush();
        }
    }

    private void drawWorld() {
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        shapeRenderer.setColor(0.45f, 0.78f, 0.35f, 1f);
        shapeRenderer.rect(0, 0, WORLD_WIDTH, 90f);

        for (Platform platform : platforms) {
            if (platform.isBroken()) {
                continue;
            }
            switch (platform.type) {
                case MOVING:
                    shapeRenderer.setColor(0.72f, 0.48f, 0.22f, 1f);
                    break;
                case BREAKABLE:
                    shapeRenderer.setColor(0.78f, 0.32f, 0.28f, 1f);
                    break;
                default:
                    shapeRenderer.setColor(0.32f, 0.68f, 0.24f, 1f);
                    break;
            }
            shapeRenderer.rect(platform.x, platform.y, platform.width, platform.height);
        }

        shapeRenderer.setColor(0.95f, 0.82f, 0.2f, 1f);
        shapeRenderer.ellipse(player.x, player.y, player.width, player.height);

        float eyeOffsetX = player.facingRight ? 20f : 8f;
        shapeRenderer.setColor(1f, 1f, 1f, 1f);
        shapeRenderer.circle(player.x + eyeOffsetX, player.y + 24f, 5f);
        shapeRenderer.circle(player.x + eyeOffsetX + 12f, player.y + 24f, 5f);

        shapeRenderer.setColor(0.1f, 0.1f, 0.1f, 1f);
        shapeRenderer.circle(player.x + eyeOffsetX + 1f, player.y + 24f, 2f);
        shapeRenderer.circle(player.x + eyeOffsetX + 13f, player.y + 24f, 2f);

        shapeRenderer.end();
    }

    private void drawHud() {
        font.setColor(Color.WHITE);
        font.draw(batch, "Score: " + score, 16f, WORLD_HEIGHT - 20f);
        font.draw(batch, "Best: " + bestScore, 16f, WORLD_HEIGHT - 50f);

        if (gameOver) {
            font.setColor(Color.BLACK);
            layout.setText(font, "Game Over");
            font.draw(batch, layout, (WORLD_WIDTH - layout.width) * 0.5f, WORLD_HEIGHT * 0.58f);

            layout.setText(font, "Tap or Space to restart");
            font.draw(batch, layout, (WORLD_WIDTH - layout.width) * 0.5f, WORLD_HEIGHT * 0.5f);
        } else {
            font.setColor(0.15f, 0.25f, 0.35f, 0.85f);
            layout.setText(font, "A/D or touch sides");
            font.draw(batch, layout, (WORLD_WIDTH - layout.width) * 0.5f, 36f);
        }
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void dispose() {
        shapeRenderer.dispose();
        batch.dispose();
        font.dispose();
    }
}
