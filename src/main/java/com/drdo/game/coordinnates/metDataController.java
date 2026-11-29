package com.drdo.game.coordinnates;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/metData")
@RequiredArgsConstructor
public class metDataController {

    private final MetDataService metDataService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MetDataResp create(@RequestBody @Valid ReqDto dto) {
        return metDataService.save(dto);
    }

    @PostMapping("/bulk")
    public ResponseEntity<List<?>> createBulk(@RequestBody @NotEmpty @Size(max = 500)
                                          List<@Valid ReqDto> dtos) {
        return ResponseEntity.ok(metDataService.saveAll(dtos));
    }

    @GetMapping
    public ResponseEntity<Page<MetDataResp>> getAll(
            @RequestParam(required = false) Integer gameId,
            @RequestParam(required = false) Integer platformId,
            @RequestParam(required = false) Integer forceId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(metDataService.getAll(gameId, platformId, forceId, page, size));
    }

}
