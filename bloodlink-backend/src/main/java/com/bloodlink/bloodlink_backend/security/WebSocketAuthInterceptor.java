
package com.bloodlink.bloodlink_backend.security;

import com.bloodlink.bloodlink_backend.entity.Donor;
import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.repo.DonorRepo;
import com.bloodlink.bloodlink_backend.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final ChatService chatService;
    private final DonorRepo donorRepo;

    private static final Pattern CHAT_DESTINATION =
            Pattern.compile("^/(?:app/chat|topic/chat)/([a-fA-F0-9-]{36})$");

    private static final Pattern DONOR_DESTINATION =
            Pattern.compile("^/topic/donor/([a-fA-F0-9-]{36})$");

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {

        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);
        StompCommand command = accessor.getCommand();

        if (command == null) {
            return message;
        }

        // Authenticate WebSocket connection using JWT
        if (StompCommand.CONNECT.equals(command)) {

            String authHeader =
                    accessor.getFirstNativeHeader("Authorization");

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                throw new AccessDeniedException("JWT token is required");
            }

            String token = authHeader.substring(7);

            try {
                String username = jwtService.extractUsername(token);

                UserDetails userDetails =
                        userDetailsService.loadUserByUsername(username);

                if (!jwtService.isTokenValid(token, userDetails)) {
                    throw new AccessDeniedException("Invalid or expired JWT");
                }

                if (!(userDetails instanceof User)) {
                    throw new AccessDeniedException("Invalid authenticated user");
                }

                Authentication authentication =
                        new UsernamePasswordAuthenticationToken(
                                userDetails,
                                null,
                                userDetails.getAuthorities()
                        );

                accessor.setUser(authentication);

            } catch (AccessDeniedException exception) {
                throw exception;
            } catch (Exception exception) {
                throw new AccessDeniedException(
                        "WebSocket authentication failed"
                );
            }

            return message;
        }

        Authentication authentication =
                accessor.getUser() instanceof Authentication auth
                        ? auth : null;

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof User user)) {

            throw new AccessDeniedException(
                    "WebSocket authentication required"
            );
        }

        String destination = accessor.getDestination();

        // Secure chat subscriptions and message sending
        if (StompCommand.SUBSCRIBE.equals(command)
                || StompCommand.SEND.equals(command)) {

            if (destination == null) {
                throw new AccessDeniedException("Destination is required");
            }

            Matcher chatMatcher =
                    CHAT_DESTINATION.matcher(destination);

            if (chatMatcher.matches()) {

                UUID matchId = UUID.fromString(chatMatcher.group(1));

                chatService.assertCanAccessConversation(matchId, user);

                // Clients can send only to /app/chat/{matchId}
                if (StompCommand.SEND.equals(command)
                        && !destination.startsWith("/app/chat/")) {

                    throw new AccessDeniedException(
                            "Messages must be sent through /app"
                    );
                }

                // Clients can subscribe only to /topic/chat/{matchId}
                if (StompCommand.SUBSCRIBE.equals(command)
                        && !destination.startsWith("/topic/chat/")) {

                    throw new AccessDeniedException(
                            "Invalid chat subscription"
                    );
                }

                return message;
            }

            // Secure existing donor emergency alert subscriptions
            Matcher donorMatcher =
                    DONOR_DESTINATION.matcher(destination);

            if (donorMatcher.matches()
                    && StompCommand.SUBSCRIBE.equals(command)) {

                UUID donorId = UUID.fromString(donorMatcher.group(1));

                Donor donor = donorRepo.findById(donorId)
                        .orElseThrow(() ->
                                new AccessDeniedException("Donor not found"));

                if (!donor.getUser().getId().equals(user.getId())) {
                    throw new AccessDeniedException(
                            "You cannot access another donor's alerts"
                    );
                }

                return message;
            }

            throw new AccessDeniedException(
                    "Unauthorized WebSocket destination"
            );
        }

        return message;
    }
}
