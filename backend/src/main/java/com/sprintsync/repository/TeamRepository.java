package com.sprintsync.repository;

import com.sprintsync.model.Team;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TeamRepository extends JpaRepository<Team, Long> {
    Optional<Team> findByJoinCode(String joinCode);
    boolean existsByJoinCode(String joinCode);

    @Query("select t from Team t join t.members m where m.id = :userId order by t.name")
    List<Team> findByMemberId(@Param("userId") Long userId);
    @Query("select distinct t from Team t left join fetch t.members order by t.name")
    List<Team> findAllWithMembers();
}
