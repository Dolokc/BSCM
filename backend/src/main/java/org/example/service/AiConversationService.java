package org.example.service;

import org.example.dto.AiMessageResponse;
import org.example.dto.AiQueryRequest;
import org.example.dto.AiQueryResponse;
import org.example.dto.AiSessionCreateRequest;
import org.example.dto.AiSessionMessageRequest;
import org.example.dto.AiSessionResponse;
import org.example.dto.NearbyShop;

import java.util.List;

public interface AiConversationService {
    AiQueryResponse query(Long userId, AiQueryRequest request, List<NearbyShop> nearbyShops);

    List<AiSessionResponse> listSessions(Long userId);

    AiSessionResponse createSession(Long userId, AiSessionCreateRequest request);

    List<AiMessageResponse> listMessages(Long userId, Long sessionId);

    AiQueryResponse sendMessage(Long userId, Long sessionId, AiSessionMessageRequest request);

    void deleteSession(Long userId, Long sessionId);
}
