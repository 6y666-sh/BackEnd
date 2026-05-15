package org.zerock.mallapi.controller;

import java.util.Map;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.zerock.mallapi.dto.PageRequestDTO;
import org.zerock.mallapi.dto.PageResponseDTO;
import org.zerock.mallapi.dto.TodoDTO;
import org.zerock.mallapi.service.TodoService;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;

@RestController
@RequiredArgsConstructor
@Log4j2
@RequestMapping("/api/todo")
@Tag(name = "Todo API", description = "Todo CRUD 및 페이지 목록 API")
public class TodoController {

  private final TodoService service;

  @Operation(summary = "Todo 단건 조회", description = "tno(번호)로 Todo 1건을 조회합니다.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "조회 성공",
          content = @Content(schema = @Schema(implementation = TodoDTO.class))),
      @ApiResponse(responseCode = "404", description = "해당 Todo 없음")
  })
  @GetMapping("/{tno}")
  public TodoDTO get(
      @Parameter(description = "Todo 번호", required = true, example = "1")
      @PathVariable(name = "tno") Long tno) {

    return service.get(tno);
  }

  @Operation(summary = "Todo 목록 조회 (페이징)", description = "page, size 파라미터로 페이징된 목록을 조회합니다.")
  @ApiResponse(responseCode = "200", description = "목록 조회 성공")
  @GetMapping("/list")
  public PageResponseDTO<TodoDTO> list(
      @Parameter(description = "페이지 요청 정보 (page, size)")
      PageRequestDTO pageRequestDTO) {

    log.info(pageRequestDTO);

    return service.list(pageRequestDTO);
  }

  @Operation(summary = "Todo 등록", description = "새로운 Todo를 등록합니다.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "등록 성공 - 생성된 tno 반환"),
      @ApiResponse(responseCode = "400", description = "잘못된 요청 데이터")
  })
  @PostMapping("/")
  public Map<String, Long> register(
      @io.swagger.v3.oas.annotations.parameters.RequestBody(
          description = "등록할 Todo 정보", required = true,
          content = @Content(schema = @Schema(implementation = TodoDTO.class)))
      @RequestBody TodoDTO todoDTO) {

    log.info("TodoDTO: " + todoDTO);

    Long tno = service.register(todoDTO);

    return Map.of("TNO", tno);
  }

  @Operation(summary = "Todo 수정", description = "tno(번호)로 Todo를 수정합니다.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "수정 성공"),
      @ApiResponse(responseCode = "404", description = "해당 Todo 없음")
  })
  @PutMapping("/{tno}")
  public Map<String, String> modify(
      @Parameter(description = "수정할 Todo 번호", required = true, example = "1")
      @PathVariable(name = "tno") Long tno,
      @RequestBody TodoDTO todoDTO) {

    todoDTO.setTno(tno);

    log.info("Modify: " + todoDTO);

    service.modify(todoDTO);

    return Map.of("RESULT", "SUCCESS");
  }

  @Operation(summary = "Todo 삭제", description = "tno(번호)로 Todo를 삭제합니다.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "삭제 성공"),
      @ApiResponse(responseCode = "404", description = "해당 Todo 없음")
  })
  @DeleteMapping("/{tno}")
  public Map<String, String> remove(
      @Parameter(description = "삭제할 Todo 번호", required = true, example = "1")
      @PathVariable(name = "tno") Long tno) {

    log.info("Remove:  " + tno);

    service.remove(tno);

    return Map.of("RESULT", "SUCCESS");
  }
}
