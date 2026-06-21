public class Vector3D {
    public double x, y, z;

    // مشيد الكلاس لتعريف نقطة أو متجه في الفضاء [cite: 122]
    public Vector3D(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    // جمع المتجهات
    public Vector3D add(Vector3D v) {
        return new Vector3D(this.x + v.x, this.y + v.y, this.z + v.z);
    }

    // طرح المتجهات (مهم جداً لحساب اتجاه النظر) [cite: 170]
    public Vector3D sub(Vector3D v) {
        return new Vector3D(this.x - v.x, this.y - v.y, this.z - v.z);
    }

    // ضرب المتجه في رقم ثابت (Scaling)
    public Vector3D mul(double s) {
        return new Vector3D(this.x * s, this.y * s, this.z * s);
    }

    // الضرب النقطي (Dot Product): حجر الأساس لحساب الإضاءة
    public double dot(Vector3D v) {
        return this.x * v.x + this.y * v.y + this.z * v.z;
    }

    // الضرب التقاطعي (Cross Product): ضروري لحساب اتجاهات الكاميرا [cite: 159]
    public Vector3D cross(Vector3D v) {
        return new Vector3D(
                this.y * v.z - this.z * v.y,
                this.z * v.x - this.x * v.z,
                this.x * v.y - this.y * v.x
        );
    }

    // حساب طول المتجه
    public double magnitude() {
        return Math.sqrt(this.dot(this));
    }

    // جعل طول المتجه يساوي 1 (Normalization)
    public Vector3D normalize() {
        double mag = magnitude();
        return (mag > 0) ? this.mul(1.0 / mag) : this;
    }

    // ضرب عنصري (Component-wise multiplication)
    // ضروري للعمليات الحسابية في PBR (الضرب الأسطري للألوان)
    public Vector3D mul(Vector3D v) {
        return new Vector3D(this.x * v.x, this.y * v.y, this.z * v.z);
    }
}