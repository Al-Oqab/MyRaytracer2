public class Ray {
    public Vector3D origin;    // نقطة الانطلاق p
    public Vector3D direction; // متجه الاتجاه v

    public Ray(Vector3D origin, Vector3D direction) {
        this.origin = origin;
        this.direction = direction.normalize(); // الاتجاه دايماً طوله 1
    }

    // المعادلة p + s*v
    public Vector3D pointAt(double s) {
        return origin.add(direction.mul(s));
    }
}