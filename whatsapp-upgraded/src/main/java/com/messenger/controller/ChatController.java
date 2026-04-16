package com.messenger.controller;

import com.messenger.dto.*;
import com.messenger.entity.Message;
import com.messenger.service.FileStorageService;
import com.messenger.service.MessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
@Slf4j
@Validated
@Tag(name = "Chat", description = "Send messages, get history, update status, upload media")
@SecurityRequirement(name = "bearerAuth")
public class ChatController {

    private final MessageService     messageService;
    private final FileStorageService fileStorageService;

    // ── POST /api/chat/send ───────────────────────────────────────────────────

    @PostMapping("/send")
    @Operation(summary = "Send a message (private or group)")
    public ResponseEntity<ApiResponse<MessageResponse>> sendMessage(
            @Valid @RequestBody SendMessageRequest request) {

        log.info("POST /api/chat/send – from={}", request.getSenderId());
        MessageResponse response = messageService.sendMessage(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Message sent.", response));
    }

    // ── GET /api/chat/messages ────────────────────────────────────────────────

    @GetMapping("/messages")
    @Operation(summary = "Get private chat history (paginated, marks messages as SEEN)")
    public ResponseEntity<ApiResponse<ChatHistoryResponse>> getChatHistory(
            @RequestParam Long userId1,
            @RequestParam Long userId2,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) int size) {

        log.info("GET /api/chat/messages – user1={}, user2={}, page={}, size={}",
                userId1, userId2, page, size);
        ChatHistoryResponse history = messageService.getChatHistory(userId1, userId2, page, size);
        return ResponseEntity.ok(ApiResponse.success("Chat history retrieved.", history));
    }

    // ── GET /api/chat/group/{groupId}/messages ────────────────────────────────

    @GetMapping("/group/{groupId}/messages")
    @Operation(summary = "Get group chat history (paginated)")
    public ResponseEntity<ApiResponse<ChatHistoryResponse>> getGroupHistory(
            @PathVariable Long groupId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) int size) {

        log.info("GET /api/chat/group/{}/messages – page={}", groupId, page);
        ChatHistoryResponse history = messageService.getGroupHistory(groupId, page, size);
        return ResponseEntity.ok(ApiResponse.success("Group history retrieved.", history));
    }

    // ── PATCH /api/chat/status ────────────────────────────────────────────────

    @PatchMapping("/status")
    @Operation(summary = "Update message status (DELIVERED or SEEN)")
    public ResponseEntity<ApiResponse<MessageResponse>> updateStatus(
            @Valid @RequestBody UpdateStatusRequest request) {

        log.info("PATCH /api/chat/status – msgId={}, status={}", request.getMessageId(), request.getStatus());
        MessageResponse response = messageService.updateMessageStatus(
                request.getMessageId(), request.getStatus());
        return ResponseEntity.ok(ApiResponse.success("Status updated.", response));
    }

    // ── POST /api/chat/upload ─────────────────────────────────────────────────

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload image or video",
               description = "Returns the media URL. Use this URL in senderId/receiverId message payload as mediaUrl.")
    public ResponseEntity<ApiResponse<String>> uploadMedia(
            @Parameter(description = "Image (JPEG/PNG/GIF/WEBP) or Video (MP4/MOV/WEBM), max 50 MB")
            @RequestParam("file") MultipartFile file) {

        log.info("POST /api/chat/upload – filename={}, size={}",
                file.getOriginalFilename(), file.getSize());
        String mediaUrl = fileStorageService.storeFile(file);
        return ResponseEntity.ok(ApiResponse.success("File uploaded successfully.", mediaUrl));
    }
}
