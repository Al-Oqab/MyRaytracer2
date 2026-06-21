public class Light {
    public Vector3D position;  // Position L im Raum
    public Vector3D color;     // Lichtfarbe (RGB)
    public double intensity;   // Leuchtstaerke

    public Light(Vector3D position, Vector3D color, double intensity) {
        this.position = position;
        this.color = color;
        this.intensity = intensity;
    }
}