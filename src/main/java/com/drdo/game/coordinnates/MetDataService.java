package com.drdo.game.coordinnates;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MetDataService {

    private final MetDataRepo metDataRepo;
    private final Mapper mapper;

    private static final int MAX_PAGE_SIZE = 200;


    @Transactional
    public MetDataResp save(ReqDto dto) {
         MetDataEntity saved = metDataRepo.saveAndFlush(mapper.toEntity(dto));
         return mapper.toResponse(saved);
    }

    // All-or-Nothing: if one ite, is invalid or duplicate the whole batch is rolled back
    @Transactional
    public List<MetDataResp> saveAll(List<ReqDto> dtos) {
//        List<MetDataEntity> entities = reqDtoS.stream().map(mapper::toEntity).toList();
//        List<MetDataEntity> saved = metDataRepo.saveAll(entities);
//        metDataRepo.flush();
//        return saved.stream().map(mapper::toResponse).toList();

        // 1. duplicate ids in the same request
        Set<Integer> ids = new HashSet<>();
        for (ReqDto d : dtos) {
            if (d.id() != null && !ids.add(d.id())) {
                throw new BadRequestException("Duplicate id in request: " + d.id());
            }
        }

        // 2. load all existing rows in one query
        Map<Integer, MetDataEntity> existing = ids.isEmpty()
                ? Map.of()
                : metDataRepo.findAllById(ids).stream()
                .collect(Collectors.toMap(MetDataEntity::getId, Function.identity()));

        // 3. reject unknown ids (whole request fails)
        List<Integer> missing = ids.stream().filter(id -> !existing.containsKey(id)).sorted().toList();
        if (!missing.isEmpty()) {
            throw new MetDataNotFoundException("Records not found for ids: " + missing);
        }

        // 4. update managed entities / build new ones, keeping request order
        List<MetDataEntity> ordered = new ArrayList<>(dtos.size());
        List<MetDataEntity> toInsert = new ArrayList<>();
        for (ReqDto d : dtos) {
            if (d.id() == null) {
                MetDataEntity e = mapper.toEntity(d);
                toInsert.add(e);
                ordered.add(e);
            } else {
                MetDataEntity e = existing.get(d.id());
                mapper.updateEntity(e, d);      // dirty checking writes it at flush
                ordered.add(e);
            }
        }

        metDataRepo.saveAll(toInsert);
        metDataRepo.flush();                    // constraint errors surface here, inside the transaction

        return ordered.stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Page<MetDataResp> getAll(Integer gameId, Integer platformId, Integer forceId, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(Math.max(page, 0), safeSize,
                Sort.by("observedAt").and(Sort.by("id")));   // id as a tiebreaker keeps paging stable
        return metDataRepo.search(gameId, platformId, forceId, pageable).map(mapper::toResponse);
    }
}
