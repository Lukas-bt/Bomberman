package iut.Entites;

/**
 * Énumération des niveaux de difficulté pour les bots.
 */
enum BotDifficulty {
    EASY(2, 2, 0.5),      // Vision réduite, réaction lente, peu de stratégie
    MEDIUM(3, 3, 0.7),    // Vision normale, réaction normale, bonne stratégie
    HARD(5, 4, 0.9);      // Vision large, réaction rapide, stratégie avancée

    public final int visionRadius;
    public final int dangerRadius;
    public final double aggressiveness; // 0.0 à 1.0

    BotDifficulty(int dangerRadius, int visionRadius, double aggressiveness) {
        this.dangerRadius = dangerRadius;
        this.visionRadius = visionRadius;
        this.aggressiveness = aggressiveness;
    }
}

public class Player {
	private String name;
    private int posX;
    private int posY;

    private PlayerState state;
    private double bombTimer;
    private int health;
    private int maxHealth;
    private int stockBombe;
    private int stockBombeMax;
    private String direction;
    private Map map;
    private int speed;
    private int bombRadius;

    private boolean isBot;
    private BotDifficulty botDifficulty;
    private Strategy strategy;

    public Player(String name, int posX, int posY,  PlayerState state, double bombTimer, int maxHealth, int stockBombeMax, Map map, int speed, int bombRadius, boolean isBot, Strategy strategy) {
        this.name = name;
        this.posX = posX;
        this.posY = posY;
        this.state = state;
        this.bombTimer = bombTimer;
        this.maxHealth = maxHealth;
        this.health = maxHealth;
        this.stockBombe = stockBombeMax;
        this.stockBombeMax = stockBombeMax;
        this.direction = "S";
        this.map = map;
        this.speed = speed;
        this.bombRadius = bombRadius;
        this.isBot = isBot;
        this.botDifficulty = BotDifficulty.MEDIUM; // Difficulté par défaut
        this.strategy = strategy;
    }

    /**
     * Constructeur avec difficulté spécifiée pour les bots.
     */
    public Player(String name, int posX, int posY,  PlayerState state, double bombTimer, int maxHealth, int stockBombeMax, Map map, int speed, int bombRadius, boolean isBot, Strategy strategy, BotDifficulty difficulty) {
        this(name, posX, posY, state, bombTimer, maxHealth, stockBombeMax, map, speed, bombRadius, isBot, strategy);
        this.botDifficulty = difficulty;
    }

    public void deplacer(String direction){
        this.direction = direction;
        if (checkBlocInFront()) {
            if (direction.equals("S")) this.posY = posY - speed;
            else if (direction.equals("W")) this.posY = posY + speed;
            else if (direction.equals("E")) this.posY = posY - speed;
            else if (direction.equals("N")) this.posY = posY + speed;
        }
    }

    public boolean checkBlocInFront() {
        int x = posX;
        int y = posY;
        if (direction.equals("S")) posY = posY - speed;
        else if (direction.equals("W")) posY = posY + speed;
        else if (direction.equals("E")) posY = posY - speed;
        else if (direction.equals("N")) posY = posY + speed;
        if (map.getCellByPixel(x, y).getContent() == Content.EMPTY || map.getCellByPixel(x, y).getContent() == Content.FIRE || map.getCellByPixel(x, y).getContent() == Content.TREASURE) {
            return true;
        }
        return false;
    }

    public void putBomb() {
        if (map.getCellByPixel(posX, posY).getContent() == Content.EMPTY) {
            Bomb bomb = new Bomb(map.getCellByPixel(posX, posY), this.bombRadius, 3);
            map.getCellByPixel(posX, posY).setContent(Content.BOMB);
        }
    }

    public void getPowerUp(PowerUp powerup) {
        if (powerup == PowerUp.SPEED) speed = (int) (speed * 1.1);
        if (powerup == PowerUp.BOMB_TIMER) bombTimer *= 0.9;
        if (powerup == PowerUp.BOMB_RADIUS) bombRadius++;
    }

    public int getPosX() {
        return posX;
    }
    public void setPosX(int posX) {
        this.posX = posX;
    }
    public int getPosY() {
        return posY;
    }
    public void setPosY(int posY) {
        this.posY = posY;
    }

    public double getBombTimer() {
        return bombTimer;
    }

    public int getHealth() {
        return health;
    }

    public int getMaxHealth() {
        return maxHealth;
    }

    public PlayerState getState() {
        return state;
    }

    public int getStockBombe() {
        return stockBombe;
    }

    public int getStockBombeMax() {
        return stockBombeMax;
    }

    public String getName() {
        return name;
    }

    public void setBombTimer(double bombTimer) {
        this.bombTimer = bombTimer;
    }

    public void setHealth(int health) {
        this.health = health;
    }

    public void setMaxHealth(int maxHealth) {
        this.maxHealth = maxHealth;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setState(PlayerState state) {
        this.state = state;
    }

    public void setStockBombe(int stockBombe) {
        this.stockBombe = stockBombe;
    }

    public void setStockBombeMax(int stockBombeMax) {
        this.stockBombeMax = stockBombeMax;
    }

    public String getDirection() {
        return direction;
    }
    public void setDirection(String direction) {
        this.direction = direction;
    }

    public BotDifficulty getBotDifficulty() {
        return botDifficulty;
    }

    public void setBotDifficulty(BotDifficulty botDifficulty) {
        this.botDifficulty = botDifficulty;
    }

    public boolean isBot() {
        return isBot;
    }

    public Strategy getStrategy() {
        return strategy;
    }

    public void setStrategy(Strategy strategy) {
        this.strategy = strategy;
    }
}