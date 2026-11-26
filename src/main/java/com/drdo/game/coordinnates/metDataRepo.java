package com.drdo.game.coordinnates;

import org.apache.catalina.LifecycleState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface metDataRepo extends JpaRepository<MetDataEntity, Integer> {

    @Query("""
            SELECT * FROM cms_acad_metData
            WHERE ST_DWithin(location, CAST(ST_SetSRID(ST_MakePoint(:lon, :lat), 4326) AS geography), :meters)
                    """)
    List<MetDataEntity> findWithin(@Param("lat") double lat,
                                   @Param("lon") double lon,
                                   @Param("meters") double meters);
}
