public class Light {
    public Vector3D position; // موقع الضوء L
    public Vector3D color;    // لون الضوء (مثلاً أبيض 1,1,1)

    public Light(Vector3D position, Vector3D color) {
        this.position = position;
        this.color = color;
    }
}