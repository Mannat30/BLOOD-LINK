
import { Client } from '@stomp/stompjs'

const WS_URL =
    import.meta.env.VITE_WS_URL || 'ws://localhost:8080/ws'

// Keep emergency alerts and private chat connections separate.
let emergencyClient = null
let chatClient = null

const getConnectHeaders = () => {
    const token = localStorage.getItem('token')

    if (!token) {
        throw new Error('JWT token is missing. Please log in again.')
    }

    return {
        Authorization: `Bearer ${token}`,
    }
}

// ==========================================
// DONOR EMERGENCY ALERT WEBSOCKET
// ==========================================

export const connectDonorWebSocket = (
    donorId,
    onEmergencyAlert
) => {
    if (!donorId) {
        console.error('Donor ID is missing')
        return () => {}
    }

    const client = new Client({
        brokerURL: WS_URL,
        connectHeaders: getConnectHeaders(),
        reconnectDelay: 5000,
        debug: () => {},

        onConnect: () => {
            console.log('Emergency alert WebSocket connected')

            client.subscribe(
                `/topic/donor/${donorId}`,
                (message) => {
                    try {
                        const alert = JSON.parse(message.body)
                        onEmergencyAlert(alert)
                    } catch (error) {
                        console.error('Failed to parse emergency alert:', error)
                    }
                }
            )
        },

        onStompError: (frame) => {
            console.error(
                'Emergency WebSocket STOMP error:',
                frame.headers['message']
            )
        },

        onWebSocketError: (error) => {
            console.error('Emergency WebSocket error:', error)
        },
    })

    emergencyClient = client
    client.activate()

    return () => {
        client.deactivate()

        if (emergencyClient === client) {
            emergencyClient = null
        }
    }
}

// ==========================================
// PRIVATE CHAT WEBSOCKET
// ==========================================

export const connectChatWebSocket = (
    matchId,
    onNewMessage,
    onError
) => {
    if (!matchId) {
        console.error('Match ID is missing')
        return () => {}
    }

    const client = new Client({
        brokerURL: WS_URL,
        connectHeaders: getConnectHeaders(),
        reconnectDelay: 5000,
        debug: () => {},

        onConnect: () => {
            console.log('Private chat WebSocket connected')

            client.subscribe(
                `/topic/chat/${matchId}`,
                (message) => {
                    try {
                        const chatMessage = JSON.parse(message.body)
                        onNewMessage(chatMessage)
                    } catch (error) {
                        console.error('Failed to parse chat message:', error)
                    }
                }
            )
        },

        onStompError: (frame) => {
            const error = new Error(
                frame.headers['message'] || 'Chat WebSocket error'
            )

            console.error(error.message)
            onError?.(error)
        },

        onWebSocketError: (error) => {
            console.error('Chat WebSocket connection error:', error)
            onError?.(error)
        },
    })

    chatClient = client
    client.activate()

    return () => {
        client.deactivate()

        if (chatClient === client) {
            chatClient = null
        }
    }
}

// ==========================================
// SEND CHAT MESSAGE
// ==========================================

export const sendChatMessage = (matchId, content) => {
    if (!chatClient || !chatClient.connected) {
        throw new Error('Chat is not connected yet')
    }

    chatClient.publish({
        destination: `/app/chat/${matchId}`,
        body: JSON.stringify({ content }),
    })
}
