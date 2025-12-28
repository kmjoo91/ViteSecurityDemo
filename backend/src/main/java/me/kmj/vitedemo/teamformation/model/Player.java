package me.kmj.vitedemo.teamformation.model;

import jakarta.persistence.*;
import me.kmj.vitedemo.teamformation.enums.Position;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Entity
@Table(name = "players")
public class Player {
    @Id
    private String id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, name = "main_position")
    private Position mainPosition;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "player_sub_positions", joinColumns = @JoinColumn(name = "player_id"))
    @Column(name = "position")
    @Enumerated(EnumType.STRING)
    private Set<Position> subPositions;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "player_mmr", joinColumns = @JoinColumn(name = "player_id"))
    @MapKeyColumn(name = "position")
    @MapKeyEnumerated(EnumType.STRING)
    @Column(name = "mmr")
    private Map<Position, Integer> mmrByPosition;

    public Player() {
        this.subPositions = new HashSet<>();
        this.mmrByPosition = new HashMap<>();
    }

    public Player(String id, String name, Position mainPosition, Set<Position> subPositions, Map<Position, Integer> mmrByPosition) {
        this.id = id;
        this.name = name;
        this.mainPosition = mainPosition;
        this.subPositions = subPositions != null ? new HashSet<>(subPositions) : new HashSet<>();
        this.mmrByPosition = mmrByPosition != null ? new HashMap<>(mmrByPosition) : new HashMap<>();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Position getMainPosition() {
        return mainPosition;
    }

    public void setMainPosition(Position mainPosition) {
        this.mainPosition = mainPosition;
    }

    public Set<Position> getSubPositions() {
        return subPositions;
    }

    public void setSubPositions(Set<Position> subPositions) {
        this.subPositions = subPositions != null ? new HashSet<>(subPositions) : new HashSet<>();
    }

    public Map<Position, Integer> getMmrByPosition() {
        return mmrByPosition;
    }

    public void setMmrByPosition(Map<Position, Integer> mmrByPosition) {
        this.mmrByPosition = mmrByPosition != null ? new HashMap<>(mmrByPosition) : new HashMap<>();
    }

    public Set<Position> getAvailablePositions() {
        Set<Position> available = new HashSet<>();
        available.add(mainPosition);
        available.addAll(subPositions);
        return available;
    }

    public Integer getMmr(Position position) {
        return mmrByPosition.getOrDefault(position, 0);
    }
}
