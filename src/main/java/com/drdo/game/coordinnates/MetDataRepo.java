package com.drdo.game.coordinnates;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MetDataRepo extends JpaRepository<MetDataEntity, Integer> {

    @Query(value = """
            SELECT * FROM cms_acad_metData
            WHERE ST_DWithin(location, CAST(ST_SetSRID(ST_MakePoint(:lon, :lat), 4326) AS geography), :meters)
    """, nativeQuery = true)
    List<MetDataEntity> findWithin(@Param("lat") double lat,
                                   @Param("lon") double lon,
                                   @Param("meters") double meters);

    @Query(value = """
    SELECT m FROM MetDataEntity m
    WHERE (:gameId IS NULL OR m.gameId = :gameId)
      AND (:platformId IS NULL OR m.platformId = :platformId)
      AND (:forceId IS NULL OR m.forceId = :forceId)
    """)
    Page<MetDataEntity> search(@Param("gameId") Integer gameId,
                               @Param("platformId") Integer platformId,
                               @Param("forceId") Integer forceId,
                               Pageable pageable);
}
