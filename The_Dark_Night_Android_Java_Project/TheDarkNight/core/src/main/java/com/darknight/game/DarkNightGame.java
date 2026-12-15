package com.darknight.game;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class DarkNightGame extends ApplicationAdapter {
    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private BitmapFont font;
    private OrthographicCamera camera;
    private final Vector2 player = new Vector2(0, 0);
    private final Vector2 aim = new Vector2(1, 0);
    private final List<Vector2> monsters = new ArrayList<>();
    private final List<Bullet> bullets = new ArrayList<>();
    private float worldW = 1600, worldH = 900;
    private float health = 100, fireCooldown = 0, spawnTimer = 0;
    private int score = 0, ammo = 30;
    private boolean gameOver = false, started = false;
    private float touchStartX, touchStartY;
    private boolean dragging = false;

    private static class Bullet {
        Vector2 p, v;
        float life = 1.2f;
        Bullet(Vector2 p, Vector2 v) { this.p = p; this.v = v; }
    }

    @Override public void create() {
        shapes = new ShapeRenderer();
        batch = new SpriteBatch();
        font = new BitmapFont();
        camera = new OrthographicCamera();
        camera.setToOrtho(false, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        for (int i = 0; i < 5; i++) spawnMonster();
    }

    private void spawnMonster() {
        float a = MathUtils.random(0, MathUtils.PI2);
        float d = MathUtils.random(430, 650);
        monsters.add(new Vector2(player.x + MathUtils.cos(a)*d, player.y + MathUtils.sin(a)*d));
    }

    @Override public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.033f);
        update(dt);
        Gdx.gl.glClearColor(0.025f, 0.03f, 0.035f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        camera.position.set(player.x, player.y, 0);
        camera.update();
        shapes.setProjectionMatrix(camera.combined);
        drawWorld();
        drawHud();
    }

    private void update(float dt) {
        if (!started || gameOver) {
            if (Gdx.input.justTouched()) {
                started = true;
                if (gameOver) reset();
            }
            return;
        }
        fireCooldown -= dt;
        spawnTimer += dt;
        float speed = 220 * dt;
        float mx = 0, my = 0;
        if (Gdx.input.isKeyPressed(Input.Keys.W) || Gdx.input.isKeyPressed(Input.Keys.UP)) my++;
        if (Gdx.input.isKeyPressed(Input.Keys.S) || Gdx.input.isKeyPressed(Input.Keys.DOWN)) my--;
        if (Gdx.input.isKeyPressed(Input.Keys.A) || Gdx.input.isKeyPressed(Input.Keys.LEFT)) mx--;
        if (Gdx.input.isKeyPressed(Input.Keys.D) || Gdx.input.isKeyPressed(Input.Keys.RIGHT)) mx++;
        if (Gdx.input.isTouched()) {
            float tx = Gdx.input.getX(), ty = Gdx.graphics.getHeight()-Gdx.input.getY();
            float w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
            if (tx < w*0.48f) {
                Vector2 worldTouch = camera.unproject(new Vector2(tx, Gdx.input.getY()));
                Vector2 delta = worldTouch.sub(player);
                if (delta.len() > 12) { delta.nor(); mx += delta.x; my += delta.y; }
            } else if (fireCooldown <= 0) {
                Vector2 target = camera.unproject(new Vector2(tx, Gdx.input.getY()));
                aim.set(target.sub(player)).nor();
                shoot();
            }
        }
        if (mx != 0 || my != 0) {
            Vector2 move = new Vector2(mx, my).nor().scl(speed);
            player.add(move);
            if (mx != 0 || my != 0) aim.set(mx, my).nor();
        }
        if ((Gdx.input.isKeyJustPressed(Input.Keys.SPACE) || Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) && fireCooldown <= 0) shoot();
        if (spawnTimer > 5 && monsters.size() < 18) { spawnMonster(); spawnTimer = 0; }
        for (Vector2 m : monsters) {
            Vector2 dir = new Vector2(player).sub(m);
            if (dir.len() > 1) m.mulAdd(dir.nor(), 82*dt);
            if (m.dst(player) < 27) health -= 24*dt;
        }
        Iterator<Bullet> bi = bullets.iterator();
        while (bi.hasNext()) {
            Bullet b = bi.next();
            b.p.mulAdd(b.v, dt); b.life -= dt;
            boolean hit = false;
            Iterator<Vector2> mi = monsters.iterator();
            while (mi.hasNext()) {
                Vector2 m = mi.next();
                if (m.dst(b.p) < 24) { mi.remove(); score += 10; hit = true; break; }
            }
            if (hit || b.life <= 0) bi.remove();
        }
        if (health <= 0) { health = 0; gameOver = true; }
    }

    private void shoot() {
        if (ammo <= 0) return;
        bullets.add(new Bullet(new Vector2(player).mulAdd(aim, 22), new Vector2(aim).scl(620)));
        ammo--; fireCooldown = 0.22f;
        if (ammo == 0) ammo = 30; // simple automatic ammo refill for this starter build
    }

    private void reset() {
        player.set(0,0); health = 100; score = 0; ammo = 30;
        monsters.clear(); bullets.clear();
        for (int i=0;i<5;i++) spawnMonster();
        gameOver = false;
    }

    private void drawWorld() {
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        // eerie ground and scattered stones
        shapes.setColor(0.045f,0.07f,0.055f,1);
        shapes.rect(player.x-worldW/2, player.y-worldH/2, worldW, worldH);
        shapes.setColor(0.10f,0.12f,0.10f,1);
        for (int i=-8;i<=8;i++) for (int j=-5;j<=5;j++)
            shapes.circle(player.x+i*105+((j%2)*30), player.y+j*105, 3);
        // trees
        shapes.setColor(0.015f,0.025f,0.018f,1);
        for (int i=-7;i<=7;i++) {
            shapes.circle(player.x+i*125, player.y+330, 34);
            shapes.circle(player.x+i*125+40, player.y-330, 38);
        }
        // bullets
        shapes.setColor(1f,0.82f,0.25f,1);
        for (Bullet b: bullets) shapes.circle(b.p.x,b.p.y,5);
        // monsters
        shapes.setColor(0.55f,0.04f,0.07f,1);
        for (Vector2 m: monsters) {
            shapes.circle(m.x,m.y,20);
            shapes.setColor(0.95f,0.8f,0.7f,1);
            shapes.circle(m.x-7,m.y+5,3); shapes.circle(m.x+7,m.y+5,3);
            shapes.setColor(0.55f,0.04f,0.07f,1);
        }
        // player
        shapes.setColor(0.2f,0.65f,0.9f,1);
        shapes.circle(player.x,player.y,17);
        shapes.setColor(0.9f,0.9f,0.95f,1);
        shapes.circle(player.x+aim.x*20,player.y+aim.y*20,5);
        shapes.end();
    }

    private void drawHud() {
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        float left = player.x-Gdx.graphics.getWidth()/2f+18;
        float top = player.y+Gdx.graphics.getHeight()/2f-25;
        font.getData().setScale(1.25f);
        font.setColor(1,1,1,1);
        if (!started) {
            font.draw(batch,"THE DARK NIGHT",player.x-115,player.y+65);
            font.draw(batch,"HORROR SURVIVAL SHOOTER",player.x-145,player.y+25);
            font.draw(batch,"TAP TO START  |  LEFT SIDE MOVE, RIGHT SIDE SHOOT",player.x-245,player.y-35);
        } else if (gameOver) {
            font.setColor(1,0.25f,0.25f,1);
            font.draw(batch,"YOU DIED",player.x-55,player.y+35);
            font.setColor(1,1,1,1);
            font.draw(batch,"SCORE: "+score+"  -  TAP TO RESTART",player.x-130,player.y-15);
        } else {
            font.draw(batch,"HEALTH: "+(int)health+"     SCORE: "+score+"     AMMO: "+ammo,left,top);
            font.draw(batch,"MOVE: WASD / LEFT TOUCH     SHOOT: SPACE / RIGHT TOUCH",left,top-28);
        }
        batch.end();
    }

    @Override public void dispose() {
        shapes.dispose(); batch.dispose(); font.dispose();
    }
}
