package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.match.MatchState;
import io.github.niqzaz.slimewars.model.Base;
import io.github.niqzaz.slimewars.model.Faction;
import io.github.niqzaz.slimewars.model.Position;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One pointer sweeps owned towers and releases on a single destination. */
final class DispatchGesture {
    static final double HIT_RADIUS = 55;
    static final double DRAG_SLOP = 22;
    // Smaller than the tap radius: grazing a nearby tower should not enroll it.
    static final double JOIN_RADIUS = 35;
    private final BattleSession session;
    private final Position origin;
    private Position cursor;
    private final Integer sourceId;
    private final Map<Integer,Long> picked = new LinkedHashMap<>();
    private boolean dragged, released;

    DispatchGesture(BattleSession session, Position origin) {
        this.session = session;
        this.origin = origin;
        this.cursor = origin;
        Base base = session.findBaseAt(origin, HIT_RADIUS);
        sourceId = base != null && base.getOwner() == Faction.PLAYER ? base.getId() : null;
        if (sourceId != null) picked.put(sourceId,base.getOwnershipRevision());
    }

    void move(Position point) {
        if (released) return;
        Position previous = cursor;
        cursor = point;
        if (origin.distanceTo(point) > DRAG_SLOP) dragged = true;
        if (!dragged || source() == null || !onBoard(point) || session.isPaused()
            || session.getState()!=MatchState.RUNNING) return;
        if(!onBoard(previous)) previous=point;
        // Sweep between events, even on devices which report sparse motion events.
        List<Encounter> hits=new ArrayList<>();
        double dx=point.x()-previous.x(),dy=point.y()-previous.y(),len2=dx*dx+dy*dy;
        for(Base base:session.getWorld().getBases()){
            if(base.getOwner()!=Faction.PLAYER||picked.containsKey(base.getId()))continue;
            Position c=base.getPosition();
            double t=len2==0?0:Math.max(0,Math.min(1,((c.x()-previous.x())*dx+(c.y()-previous.y())*dy)/len2));
            double x=previous.x()+dx*t,y=previous.y()+dy*t;
            if(Math.hypot(x-c.x(),y-c.y())<=JOIN_RADIUS)hits.add(new Encounter(base,t));
        }
        hits.sort(Comparator.comparingDouble(Encounter::along).thenComparingInt(e->e.base().getId()));
        for(Encounter e:hits)picked.put(e.base().getId(),e.base().getOwnershipRevision());
    }
    private record Encounter(Base base,double along){}

    private Base valid(int id,long revision){
        Base b=session.getWorld().getBase(id);
        return b!=null&&b.getOwner()==Faction.PLAYER&&b.getOwnershipRevision()==revision?b:null;
    }
    Base source() { return sourceId==null?null:valid(sourceId,picked.get(sourceId)); }

    Base hover() {
        Base source = source();
        if (!dragged || source == null || !onBoard(cursor)) return null;
        Base target = session.findBaseAt(cursor, HIT_RADIUS);
        return target != null && target.getId() != source.getId() ? target : null;
    }

    boolean isSelected(Base base) {
        Long revision=picked.get(base.getId());
        return revision!=null&&valid(base.getId(),revision)!=null;
    }

    /** The hovered allied destination never sends to itself. */
    List<Base> sendingSources(){
        if(source()==null)return List.of();
        Base target=hover();
        List<Base> sources=new ArrayList<>();
        for(var e:picked.entrySet()){
            Base b=valid(e.getKey(),e.getValue());
            if(b!=null&&(target==null||b.getId()!=target.getId()))sources.add(b);
        }
        return sources;
    }
    boolean blocked() {
        Base b=hover();
        if (b==null || session.getWorld().border().gates().isEmpty()) return false;
        for(Base from:sendingSources())
            if (session.sendSizeFrom(from)>0 && !session.getWorld().canMarch(from,b)) return true;
        return false;
    }
    long totalSendSize(){
        return sendingSources().stream().mapToLong(session::sendSizeFrom).sum();
    }
    int sendingCount(){
        return (int)sendingSources().stream().filter(b->session.sendSizeFrom(b)>0).count();
    }

    Position cursor() { return cursor; }
    boolean isDragging() {
        return !released && dragged && source() != null && !session.isPaused() && session.getState() == MatchState.RUNNING;
    }

    BattleSession.Action release(Position point) {
        if(released)return BattleSession.Action.CANCELLED;
        move(point);
        released=true;
        if (!onBoard(point)) {
            session.cancelSelection();
            return BattleSession.Action.CANCELLED;
        }
        if (!dragged) return session.clickAt(point,HIT_RADIUS);
        Base target = hover();
        Base source = source();
        if (source == null || target == null) {
            session.cancelSelection();
            return BattleSession.Action.CANCELLED;
        }
        List<Integer> sources=sendingSources().stream().map(Base::getId).collect(java.util.stream.Collectors.toList());
        if(sources.size()==1)return session.dispatchFrom(sources.get(0),target.getId());
        return session.dispatchGroup(sources,target.getId());
    }

    static boolean onBoard(Position point) {
        return point.y() >= HudLayout.BOARD_BOTTOM && point.y() <= HudLayout.BOARD_TOP;
    }
}
