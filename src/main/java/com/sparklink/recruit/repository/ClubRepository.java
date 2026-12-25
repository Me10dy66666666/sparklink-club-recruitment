package com.sparklink.recruit.repository;

import com.sparklink.recruit.domain.Club;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClubRepository extends JpaRepository<Club, Long> {

    List<Club> findAllByOrderByIdAsc();

    Optional<Club> findByName(String name);
}
