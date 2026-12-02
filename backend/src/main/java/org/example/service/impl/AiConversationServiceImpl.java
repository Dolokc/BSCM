package org.example.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.example.dto.AiKnowledgeDocument;
import org.example.dto.AiMemoryMessage;
import org.example.dto.AiMessageResponse;
import org.example.dto.AiQueryRequest;
import org.example.dto.AiQueryResponse;
import org.example.dto.AiSessionCreateRequest;
import org.example.dto.AiSessionMessageRequest;
import org.example.dto.AiSessionResponse;
import org.example.dto.NearbyShop;
import org.example.entity.AiConversation;
import org.example.entity.AiMessage;
import org.example.mapper.AiConversationMapper;
import org.example.mapper.AiMessageMapper;
import org.example.mapper.UserMapper;
import org.example.util.AiKnowledgeRetriever;
import org.example.util.AiQueryUtil;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class AiConversationServiceImpl implements org.example.service.AiConversationService {
    private static final int MEMORY_MESSAGE_LIMIT = 12;
    private static final int MAX_MESSAGE_LENGTH = 4000;

    private final UserMapper userMapper;
    private final AiConversationMapper conversationMapper;
    private final AiMessageMapper messageMapper;
    private final AiKnowledgeRetriever knowledgeRetriever;
    private final AiQueryUtil aiQueryUtil;

    public AiConversationServiceImpl(
            UserMapper userMapper,
            AiConversationMapper conversationMapper,
            AiMessageMapper messageMapper,
            AiKnowledgeRetriever knowledgeRetriever,
            AiQueryUtil aiQueryUtil
    ) {
        this.userMapper = userMapper;
        this.conversationMapper = conversationMapper;
        this.messageMapper = messageMapper;
        this.knowledgeRetriever = knowledgeRetriever;
        this.aiQueryUtil = aiQueryUtil;
    }

    @Override
    public AiQueryResponse query(Long userId, AiQueryRequest request, List<NearbyShop> nearbyShops) {
        validateMessage(request == null ? null : request.message());
        AiConversation conversation = resolveConversation(userId, request.conversationId());
        return completeTurn(userId, conversation, request.message(), nearbyShops);
    }

    @Override
    public List<AiSessionResponse> listSessions(Long userId) {
        requireUser(userId);
        return conversationMapper.selectList(Wrappers.<AiConversation>lambdaQuery()
                        .eq(AiConversation::getUserId, userId)
                        .orderByDesc(AiConversation::getUpdatedAt))
                .stream()
                .map(this::toSessionResponse)
                .toList();
    }

    @Override
    @Transactional
    public AiSessionResponse createSession(Long userId, AiSessionCreateRequest request) {
        requireUser(userId);
        String title = request == null || request.title() == null || request.title().isBlank()
                ? "新对话"
                : request.title().trim();
        if (title.length() > 200) {
            title = title.substring(0, 200);
        }
        return toSessionResponse(insertConversation(userId, title));
    }

    @Override
    public List<AiMessageResponse> listMessages(Long userId, Long sessionId) {
        AiConversation conversation = requireConversation(userId, sessionId);
        return messageMapper.selectList(Wrappers.<AiMessage>lambdaQuery()
                        .eq(AiMessage::getConversationId, conversation.getId())
                        .orderByAsc(AiMessage::getCreatedAt)
                        .orderByAsc(AiMessage::getId))
                .stream()
                .map(message -> new AiMessageResponse(
                        message.getId(), message.getRole(), message.getContent(), message.getCreatedAt()))
                .toList();
    }

    @Override
    public AiQueryResponse sendMessage(Long userId, Long sessionId, AiSessionMessageRequest request) {
        validateMessage(request == null ? null : request.message());
        AiConversation conversation = requireConversation(userId, sessionId);
        return completeTurn(userId, conversation, request.message(), List.of());
    }

    @Override
    @Transactional
    public void deleteSession(Long userId, Long sessionId) {
        AiConversation conversation = requireConversation(userId, sessionId);
        conversationMapper.deleteById(conversation.getId());
    }

    private AiQueryResponse completeTurn(
            Long userId,
            AiConversation conversation,
            String rawMessage,
            List<NearbyShop> nearbyShops
    ) {
        String message = rawMessage.trim();
        List<AiMemoryMessage> memory = loadRecentMessages(conversation.getId());
        List<AiKnowledgeDocument> documents = knowledgeRetriever.retrieve(message);
        String answer = aiQueryUtil.query(message, nearbyShops, memory, documents);

        persistMessage(conversation.getId(), "user", message);
        persistMessage(conversation.getId(), "assistant", answer);
        if ("新对话".equals(conversation.getTitle())) {
            conversation.setTitle(message.length() > 30 ? message.substring(0, 30) : message);
        }
        conversation.setUpdatedAt(LocalDateTime.now());
        conversationMapper.updateById(conversation);
        return new AiQueryResponse(answer, aiQueryUtil.getModel(), conversation.getId());
    }

    private List<AiMemoryMessage> loadRecentMessages(Long conversationId) {
        List<AiMessage> recent = messageMapper.selectList(Wrappers.<AiMessage>lambdaQuery()
                .eq(AiMessage::getConversationId, conversationId)
                .orderByDesc(AiMessage::getCreatedAt)
                .orderByDesc(AiMessage::getId)
                .last("LIMIT " + MEMORY_MESSAGE_LIMIT));
        if (recent == null || recent.isEmpty()) {
            return List.of();
        }
        List<AiMessage> ordered = new ArrayList<>(recent);
        ordered.sort(Comparator.comparing(AiMessage::getCreatedAt).thenComparing(AiMessage::getId));
        return ordered.stream().map(message -> new AiMemoryMessage(message.getRole(), message.getContent())).toList();
    }

    private AiConversation resolveConversation(Long userId, String conversationId) {
        requireUser(userId);
        if (conversationId != null && !conversationId.isBlank()) {
            try {
                return requireConversation(userId, Long.valueOf(conversationId.trim()));
            } catch (NumberFormatException exception) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "会话 ID 格式不正确");
            }
        }

        AiConversation latest = conversationMapper.selectOne(Wrappers.<AiConversation>lambdaQuery()
                .eq(AiConversation::getUserId, userId)
                .orderByDesc(AiConversation::getUpdatedAt)
                .last("LIMIT 1"));
        return latest == null ? insertConversation(userId, "新对话") : latest;
    }

    private AiConversation insertConversation(Long userId, String title) {
        AiConversation conversation = new AiConversation();
        conversation.setUserId(userId);
        conversation.setTitle(title);
        conversation.setCreatedAt(LocalDateTime.now());
        conversation.setUpdatedAt(LocalDateTime.now());
        conversationMapper.insert(conversation);
        return conversation;
    }

    private void persistMessage(Long conversationId, String role, String content) {
        AiMessage message = new AiMessage();
        message.setConversationId(conversationId);
        message.setRole(role);
        message.setContent(content);
        message.setCreatedAt(LocalDateTime.now());
        messageMapper.insert(message);
    }

    private AiConversation requireConversation(Long userId, Long sessionId) {
        if (sessionId == null || sessionId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "会话 ID 无效");
        }
        AiConversation conversation = conversationMapper.selectOne(Wrappers.<AiConversation>lambdaQuery()
                .eq(AiConversation::getId, sessionId)
                .eq(AiConversation::getUserId, userId));
        if (conversation == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "会话不存在或无权访问");
        }
        return conversation;
    }

    private void requireUser(Long userId) {
        if (userId == null || userMapper.selectById(userId) == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "登录状态已失效，请重新登录");
        }
    }

    private void validateMessage(String message) {
        if (message == null || message.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "AI 查询内容不能为空");
        }
        if (message.length() > MAX_MESSAGE_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "AI 查询内容不能超过 4000 字");
        }
    }

    private AiSessionResponse toSessionResponse(AiConversation conversation) {
        return new AiSessionResponse(
                conversation.getId(),
                conversation.getTitle(),
                conversation.getCreatedAt(),
                conversation.getUpdatedAt()
        );
    }
}
