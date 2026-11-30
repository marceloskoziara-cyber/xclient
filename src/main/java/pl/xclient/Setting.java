package pl.xclient;

public abstract class Setting {
    public final String name;
    protected Setting(String name) { this.name = name; }

    public static class Bool extends Setting {
        public boolean value;
        public Bool(String name, boolean value) { super(name); this.value = value; }
    }

    public static class Number extends Setting {
        public final double min, max;
        public double value;
        public Number(String name, double min, double max, double value) {
            super(name); this.min = min; this.max = max; this.value = value;
        }
        public float f() { return (float) value; }
    }

    public static class Mode extends Setting {
        public final String[] modes;
        public int index;
        public Mode(String name, String... modes) { super(name); this.modes = modes; }
        public String get() { return modes[index]; }
        public void cycle() { index = (index + 1) % modes.length; }
    }
}
