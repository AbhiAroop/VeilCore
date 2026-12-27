package com.server.entities.mobs.modeled;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.util.Vector;

import com.server.entities.mobs.modeled.ModeledMob.Ability;

/** A snapshot of where a cast is aimed. The warning and impact use the same geometry. */
record AttackVolume(Ability ability, Location origin, Location aim, Vector forward) {
    static AttackVolume aimed(Ability ability, Location origin, Location target) {
        Vector forward = target.toVector().subtract(origin.toVector()).setY(0);
        if (forward.lengthSquared() < 1.0e-6) {
            forward = origin.getDirection().setY(0);
            if (forward.lengthSquared() < 1.0e-6) forward = new Vector(0, 0, 1);
        }
        return new AttackVolume(ability, origin.clone(), target.clone(), forward.normalize());
    }

    Location center() {
        return switch (ability.shape()) {
            case AREA -> aim;
            case DASH -> origin.clone().add(forward.clone().multiply(dashDistance() / 2));
            default -> origin;
        };
    }

    double radius() {
        return switch (ability.shape()) {
            case AREA -> ability.width();
            case DASH -> dashDistance() / 2 + ability.width();
            case LINE -> Math.hypot(ability.range(), ability.width());
            default -> ability.range();
        };
    }

    boolean contains(Location target, double reach) {
        if (target.getWorld() != origin.getWorld()) return false;
        Vector delta = target.toVector().subtract(origin.toVector());
        if (Math.abs(target.getY() - center().getY()) > 2.5) return false;
        delta.setY(0);
        double forwardDistance = delta.dot(forward);
        double sideways = Math.abs(delta.getX() * forward.getZ() - delta.getZ() * forward.getX());
        return switch (ability.shape()) {
            case AREA -> aim.distanceSquared(target) <= ability.width() * ability.width();
            case RING -> origin.distanceSquared(target) <= ability.range() * ability.range();
            case ARC, CONE -> delta.lengthSquared() <= ability.range() * ability.range()
                    && forwardDistance >= delta.length() * Math.cos(halfAngle());
            case LINE -> forwardDistance >= 0 && forwardDistance <= ability.range() && sideways <= ability.width();
            case DASH -> forwardDistance >= -.5 && forwardDistance <= Math.min(dashDistance(), reach)
                    && sideways <= ability.width();
            default -> false;
        };
    }

    double dashDistance() {
        return Math.min(ability.range(), Math.max(1, origin.distance(aim)));
    }

    void outline(Particle particle) {
        switch (ability.shape()) {
            case AREA -> circle(aim, ability.width(), particle);
            case RING, SUMMON, STANCE -> circle(origin, ability.range(), particle);
            case ARC, CONE -> {
                for (int point = 0; point <= 16; point++) {
                    double angle = halfAngle() * (point / 8.0 - 1);
                    Vector ray = forward.clone().rotateAroundY(angle);
                    mark(origin.clone().add(ray.multiply(ability.range())), particle);
                }
                edge(forward.clone().rotateAroundY(halfAngle()), ability.range(), particle);
                edge(forward.clone().rotateAroundY(-halfAngle()), ability.range(), particle);
            }
            case DASH, LINE -> {
                double length = ability.shape() == ModeledMob.Shape.DASH ? dashDistance() : ability.range();
                Vector edge = new Vector(forward.getZ(), 0, -forward.getX()).multiply(ability.width());
                for (int point = 0; point <= 16; point++) {
                    Location along = origin.clone().add(forward.clone().multiply(length * point / 16));
                    mark(along.clone().add(edge), particle);
                    mark(along.subtract(edge), particle);
                }
            }
        }
    }

    private double halfAngle() {
        return Math.toRadians(ability.shape() == ModeledMob.Shape.ARC ? 75 : 35);
    }

    private void edge(Vector direction, double length, Particle particle) {
        for (int point = 1; point <= 6; point++) {
            mark(origin.clone().add(direction.clone().multiply(length * point / 6)), particle);
        }
    }

    private void circle(Location center, double radius, Particle particle) {
        for (int point = 0; point < 24; point++) {
            double angle = point * Math.TAU / 24;
            mark(center.clone().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius), particle);
        }
    }

    private void mark(Location point, Particle particle) {
        point.getWorld().spawnParticle(particle, point.add(0, .2, 0), 1, 0, 0, 0, 0);
    }
}
