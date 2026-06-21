public class Camera {
    public Vector3D position; // موقع الكاميرا c في الفضاء
    public Vector3D v, r, u;  // متجهات الأساس المتعامد (النظر، اليمين، الأعلى)
    public double width, height; // الحجم الفيزيائي لمستوي الصورة

    /**
     * مشيد الكاميرا بناءً على موقع ونقطة تركيز
     * @param pos موقع الكاميرا c
     * @param target النقطة التي يتم التركيز عليها a
     * @param w عرض مستوي الصورة
     * @param h ارتفاع مستوي الصورة
     */
    public Camera(Vector3D pos, Vector3D target, double w, double h) {
        this.position = pos;
        this.width = w;
        this.height = h;

        // 1. حساب اتجاه النظر v وتطبيعه (طوله = 1)
        this.v = target.sub(pos).normalize();

        // 2. تحديد المتجه "للأعلى" الافتراضي (World Up)
        Vector3D worldUp = new Vector3D(0, 1, 0);

        // 3. حساب متجه اليمين r عبر الضرب التقاطعي
        this.r = v.cross(worldUp).normalize();

        // 4. حساب متجه الأعلى الخاص بالكاميرا u
        this.u = r.cross(v).normalize();
    }

    /**
     * توليد شعاع يمر من الكاميرا عبر بكسل معين
     * @param x إحداثي البكسل الأفقي
     * @param y إحداثي البكسل الرأسي
     * @param resX الدقة الأفقية للشاشة (مثلاً 1024)
     * @param resY الدقة الرأسية للشاشة (مثلاً 768)
     */
    public Ray getRay(double x, double y, int resX, int resY) {
        // تحويل إحداثيات الشاشة إلى إحداثيات نسبية من -0.5 إلى 0.5
        double sx = (x / (double) resX) - 0.5;
        double sy = (y / (double) resY) - 0.5;

        // حساب الإزاحة الفعلية في الفضاء بناءً على حجم مستوي الصورة
        double worldX = sx * width;
        double worldY = sy * height;

        // اتجاه الشعاع = اتجاه النظر + الإزاحة يميناً + الإزاحة للأعلى
        Vector3D rayDirection = v.add(r.mul(worldX)).add(u.mul(worldY));

        // إرجاع شعاع جديد ينطلق من موقع الكاميرا
        return new Ray(this.position, rayDirection);
    }
}