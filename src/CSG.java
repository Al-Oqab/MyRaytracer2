import java.util.ArrayList;
import java.util.List;

/**
 * Constructive Solid Geometry (Folien 81-90).
 * Verknuepft zwei Objekte A und B zu einem neuen soliden Objekt:
 *   VEREINIGUNG (Union):    innen, wenn in A ODER in B
 *   SCHNITT (Intersection): innen, wenn in A UND in B
 *   DIFFERENZ (Difference): innen, wenn in A UND NICHT in B
 *
 * Idee: Wir laufen mit dem Strahl an allen Schnittpunkten von A und B
 * entlang und merken uns dabei, ob wir gerade in A bzw. in B sind.
 * Immer wenn sich der KOMBINIERTE Zustand (innen/aussen des Ergebnisses)
 * aendert, liegt dort eine Oberflaeche des CSG-Koerpers -> ein Hit.
 *
 * Weil A und B selbst SceneObjects sind, funktioniert auch CSG von CSG.
 */
public class CSG implements SceneObject {
    public enum Op { UNION, INTERSECTION, DIFFERENCE }

    public Op op;
    public SceneObject a, b;

    public CSG(Op op, SceneObject a, SceneObject b) {
        this.op = op;
        this.a = a;
        this.b = b;
    }

    private boolean combine(boolean inA, boolean inB) {
        switch (op) {
            case UNION:        return inA || inB;
            case INTERSECTION: return inA && inB;
            case DIFFERENCE:   return inA && !inB;
        }
        return false;
    }

    @Override
    public boolean isInside(Vector3D p) {
        return combine(a.isInside(p), b.isInside(p));
    }

    /** Sortierbares Ereignis: ein Schnittpunkt plus Info, von welchem Teilobjekt er kommt. */
    private static class Event {
        Hit hit;
        boolean fromA;
        Event(Hit hit, boolean fromA) { this.hit = hit; this.fromA = fromA; }
    }

    @Override
    public List<Hit> intersect(Ray ray) {
        double EPS = 1e-9;

        // 1) Alle Schnittpunkte beider Teile einsammeln (nur nach vorne, s > 0)
        List<Event> events = new ArrayList<>();
        for (Hit h : a.intersect(ray)) if (h.s > EPS) events.add(new Event(h, true));
        for (Hit h : b.intersect(ray)) if (h.s > EPS) events.add(new Event(h, false));
        events.sort((x, y) -> Double.compare(x.hit.s, y.hit.s));

        // 2) Anfangszustand am Strahlstart bestimmen
        boolean inA = a.isInside(ray.origin);
        boolean inB = b.isInside(ray.origin);
        boolean inResult = combine(inA, inB);

        // 3) Strahl entlanglaufen; bei jedem Zustandswechsel eine Oberflaeche melden
        List<Hit> result = new ArrayList<>();
        for (Event e : events) {
            if (e.fromA) inA = e.hit.entering; else inB = e.hit.entering;
            boolean now = combine(inA, inB);

            if (now != inResult) {
                Vector3D n = e.hit.normal;
                // Bei der Differenz bildet die Innenwand von B die Oberflaeche
                // -> Normale umdrehen, damit sie nach aussen zeigt (Folie 87)
                if (op == Op.DIFFERENCE && !e.fromA) n = n.mul(-1.0);
                result.add(new Hit(e.hit.s, n, e.hit.material, now));
                inResult = now;
            }
        }
        return result; // bereits aufsteigend nach s sortiert
    }
}