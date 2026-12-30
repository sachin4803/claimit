package com.claimit.place;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SafePlaceRepository extends JpaRepository<SafePlace, Long> {

    @Query("""
            select p from SafePlace p
            where p.latitude between :south and :north and p.longitude between :west and :east
            """)
    List<SafePlace> findInside(@Param("south") double south, @Param("north") double north,
                               @Param("west") double west, @Param("east") double east);
}
