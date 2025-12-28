package me.kmj.vitedemo.teamformation.repository;

import me.kmj.vitedemo.teamformation.model.Player;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;

@Repository
public interface PlayerRepository extends JpaRepository<Player, String> {
    List<Player> findAllByIdIn(Set<String> ids);
}
