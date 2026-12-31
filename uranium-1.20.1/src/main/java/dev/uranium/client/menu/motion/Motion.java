package dev.uranium.client.menu.motion;

public final class Motion {
   public static final double LONG_AGO = 9.0;
   public static final double LONGEST_STEP = 0.05;
   private static final double DOT_FLIGHT = 0.15;
   private static final double DOT_BOUNCE = 0.08;
   private static final double DOT_BOUNCE_HEIGHT = 2.4;
   private static final double DOT_DRIFT = 14.0;
   public static final int TITLE_RUNNER_OVERSHOOT = 7;
   public static final double LOGO_LOOP = 6.0;
   public static final double LOGO_FIRST_HIT = 0.7;
   public static final double LOGO_LETTER_GAP = 0.17;
   public static final double LOGO_SPARK_LIFE = 1.5;
   private static final int LOGO_LAST_LETTER = 6;
   public static final int NEUTRON_TAIL = 22;
   private static final int[] PICTURE_BLOCKS = new int[]{10, 5, 3, 1};
   private static final double PICTURE_STEP = 0.045;
   public static final double PING_SCAN = 0.7;
   public static final double PING_PALE = 0.3;

   private Motion() {
   }

   public static double clamp01(double value) {
      return Math.min(1.0, Math.max(0.0, value));
   }

   public static double mod(double a, double b) {
      return (a % b + b) % b;
   }

   public static double hash(double n) {
      double x = Math.sin(n * 127.1 + 11.7) * 43758.5453;
      return x - Math.floor(x);
   }

   public static double stepLight(double light, boolean focused, double seconds, boolean motion) {
      double target = focused ? 1.0 : 0.0;
      return motion ? light + (target - light) * Math.min(1.0, seconds * (focused ? 18 : 52)) : target;
   }

   public static double dotEase(double sinceFocus) {
      double p = clamp01(sinceFocus / 0.15);
      return 0.5 * p * p * (3.0 - 2.0 * p) + 0.5 * (1.0 - (1.0 - p) * (1.0 - p));
   }

   private static double dotBounce(double sinceFocus) {
      double landed = sinceFocus - 0.15;
      return landed > 0.0 && landed < 0.08 ? Math.sin(landed / 0.08 * Math.PI) * 2.4 : 0.0;
   }

   public static double dotOffset(double sinceFocus, int side, double travel) {
      return side * ((1.0 - dotEase(sinceFocus)) * travel - dotBounce(sinceFocus));
   }

   public static double dotAlpha(double sinceFocus) {
      return clamp01(clamp01(sinceFocus / 0.15) * 5.0);
   }

   public static int dotTrail(double sinceFocus, double travel) {
      return (int)Math.floor((1.0 - dotEase(sinceFocus)) * travel * 0.34 + 0.5);
   }

   public static double dotTrailAlpha(int distance, int trail, double alpha) {
      return (1.0 - distance / (trail + 2.0)) * 0.75 * alpha;
   }

   public static double dotFlash(double sinceFocus) {
      double landed = sinceFocus - 0.15;
      return landed > 0.0 ? Math.exp(-landed * 10.0) : 0.0;
   }

   public static double dotLeaveOffset(double light, int side) {
      return side * (1.0 - light) * 14.0;
   }

   public static double ignition(double age, int i, int count) {
      return age - 0.05 - i * Math.min(0.022, 0.3 / count);
   }

   public static double heat(double ignition, boolean focused, double sinceFocus, double sinceChange) {
      double lit = ignition < 0.0 ? 0.0 : Math.exp(-ignition * 7.0) * 0.9;
      return Math.max(Math.max(lit, focused ? 1.0 - sinceFocus * 2.4 : 0.0), 1.0 - sinceChange * 3.0);
   }

   public static double titleLevel(double age, int i) {
      double lit = age - 0.08 - i * 0.045;
      return lit < 0.0 ? 0.2 : 0.9 + 1.1 * Math.exp(-lit * 4.5);
   }

   public static double titleRunner(double age) {
      return (age - 0.08) / 0.045;
   }

   public static double titleRunnerAlpha(double position, int letters) {
      return position < letters ? 1.0 : 1.0 - (position - letters) / 7.0;
   }

   public static double sliderShimmer(double ignition, int cell) {
      return ignition > 0.0 ? Math.exp(-Math.abs(ignition * 70.0 - cell * 2) * 0.35) : 0.0;
   }

   public static double logoTime(double time) {
      return mod(time, 6.0);
   }

   public static double logoHit(int letter) {
      return 0.7 + letter * 0.17;
   }

   public static double logoLevel(double loopTime, int letter) {
      double since = mod(loopTime - logoHit(letter), 6.0);
      return 0.3 + 0.72 * Math.exp(-Math.max(0.0, since - 0.5) * 0.55) + 1.15 * Math.exp(-since * 5.5);
   }

   public static double neutronX(double loopTime, double logoX) {
      double p = loopTime / 0.7;
      double from = Math.max(-logoX, -230.0);
      return logoX + from - from * p * p * (0.4 + 0.6 * p);
   }

   public static double neutronAlpha(double loopTime) {
      return clamp01(loopTime / 0.7 * 4.0);
   }

   public static double neutronTailAlpha(int square, double loopTime) {
      return (1.0 - square / 23.0) * 0.7 * neutronAlpha(loopTime);
   }

   public static int logoSparks(int letter) {
      return letter == 6 ? 16 : 6;
   }

   private static double logoSparkAngle(int letter, int spark) {
      double h = hash(letter * 31 + spark);
      return letter == 6 ? (h - 0.5) * 2.5 : (spark % 2 == 1 ? 1 : -1) * (1.05 + h * 1.05);
   }

   private static double logoSparkDistance(int letter, int spark, double sinceHit) {
      return (letter == 6 ? 70 : 34) * (0.5 + hash(letter * 17 + spark + 3)) * (1.0 - Math.exp(-sinceHit * 2.6));
   }

   public static double logoSparkX(int letter, int spark, double sinceHit) {
      boolean last = letter == 6;
      return (last ? 8 : 0) + Math.cos(logoSparkAngle(letter, spark)) * logoSparkDistance(letter, spark, sinceHit) * (last ? 1.5 : 1.0);
   }

   public static double logoSparkY(int letter, int spark, double sinceHit) {
      return Math.sin(logoSparkAngle(letter, spark)) * (logoSparkDistance(letter, spark, sinceHit) + (letter == 6 ? 0 : 12));
   }

   public static double logoSparkAlpha(double sinceHit) {
      return Math.pow(1.0 - sinceHit / 1.5, 1.6);
   }

   public static int logoSparkSize(double sinceHit) {
      return sinceHit < 0.35 ? 3 : (sinceHit < 0.8 ? 2 : 1);
   }

   public static boolean logoSparkIsWhite(double sinceHit) {
      return sinceHit < 0.25;
   }

   public static boolean logoSparkGlows(int letter, int spark) {
      return letter == 6 && spark % 4 == 0;
   }

   public static int pictureBlock(double sinceChosen) {
      return PICTURE_BLOCKS[(int)Math.min(PICTURE_BLOCKS.length - 1, sinceChosen / 0.045)];
   }

   public static int pingBars(long milliseconds) {
      return milliseconds <= 0L ? 0 : (milliseconds < 50L ? 5 : (milliseconds < 100L ? 4 : (milliseconds < 150L ? 3 : (milliseconds < 250L ? 2 : 1))));
   }

   public static double pingRowTime(double sinceRefresh, int row) {
      return sinceRefresh - row * 0.12;
   }

   public static int pingRunner(double time, int row) {
      return (int)mod(Math.floor(time * 12.0 + row), 5.0);
   }

   public static double chunkCell(double progress, int i, int j) {
      return progress * 1.17 - (Math.hypot(i - 7, j - 7) / 10.6 + hash(i * 3 + j * 41) * 0.16);
   }

   public static boolean chunkCellIsDark(int i, int j) {
      return hash(i + j * 17) > 0.55;
   }

   public static double figureTurn(boolean showBack, double time, boolean motion) {
      return (showBack ? 2.5915926535897933 : 0.5) + (motion ? Math.sin(time * 0.6) * 0.16 : 0.0);
   }

   public static double capeAngle(double time, boolean motion) {
      return 0.13 + (motion ? 0.035 * Math.sin(time * 1.3) : 0.0);
   }
}
