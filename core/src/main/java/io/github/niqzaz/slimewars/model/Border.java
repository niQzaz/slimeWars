package io.github.niqzaz.slimewars.model;

import java.util.List;

/** A static border. Territory is geometric and never changes when a tower falls. */
public record Border(int x, List<Gate> gates) {
    public static final Border OPEN = new Border(0, List.of());
    public record Gate(int leftId, int rightId, int y) {
        public Gate {
            if (leftId <= 0 || rightId <= 0 || leftId == rightId)
                throw new IllegalArgumentException("Invalid gate posts");
        }
        public int other(int id) { return id == leftId ? rightId : id == rightId ? leftId : 0; }
    }

    public Border {
        gates = List.copyOf(gates);
        int last = 0;
        var ids = new java.util.HashSet<Integer>();
        for (Gate g : gates) {
            if (x<=0 || g.y()-last<120 || !ids.add(g.leftId()) || !ids.add(g.rightId()))
                throw new IllegalArgumentException("Gate openings or posts overlap");
            last = g.y();
        }
    }

    public void validate(Base b) {
        if (gates.isEmpty()) return;
        Position p=b.getPosition();
        if (Math.abs(p.x()-x)<70) throw new IllegalArgumentException("Tower touches border");
        for (Gate gate:gates) if (gate.other(b.getId())!=0) {
            if (p.y()!=gate.y() || (p.x()<x)!=(gate.leftId()==b.getId()))
                throw new IllegalArgumentException("Posts must face one another through the opening");
        }
    }

    public int opposite(int id) {
        for (Gate g:gates) if (g.other(id)!=0) return g.other(id);
        return 0;
    }

    public boolean separates(Base a, Base b) {
        return !gates.isEmpty() && (a.getPosition().x()<x)!=(b.getPosition().x()<x);
    }

    /** Even a shot geometrically passing through an opening must start and end at its posts. */
    public boolean allows(Base a, Base b) {
        return a!=null && b!=null && a!=b &&
            (!separates(a,b) || opposite(a.getId())==b.getId());
    }
}
