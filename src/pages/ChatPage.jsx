
import { useEffect, useState, useRef } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { HiArrowLeft, HiPaperAirplane, HiLockClosed } from 'react-icons/hi'
import { toast } from 'react-toastify'

import {
    chatService
} from '../services/apiService'

import {
    connectChatWebSocket,
    sendChatMessage
} from '../services/websocketService'

const ChatPage = () => {
    const { matchId } = useParams()
    const navigate = useNavigate()

    const user = JSON.parse(localStorage.getItem('user') || '{}')
    const isDonor = user.role === 'DONOR'

    const [messages, setMessages] = useState([])
    const [message, setMessage] = useState('')
    const [loading, setLoading] = useState(true)
    const [contactStatus, setContactStatus] = useState(null)
    const [sending, setSending] = useState(false)

    const bottomRef = useRef(null)

    const loadMessages = async () => {
        try {
            const response = await chatService.getMessages(matchId)
            setMessages(response.data || [])
        } catch (error) {
            console.error('Chat history error:', error)
            toast.error(
                error.response?.data?.message ||
                'Unable to load chat messages'
            )
        } finally {
            setLoading(false)
        }
    }

    const loadContactStatus = async () => {
        try {
            const response =
                await chatService.getContactSharingStatus(matchId)

            setContactStatus(response.data)
        } catch (error) {
            console.error('Contact status error:', error)
        }
    }

    useEffect(() => {
        if (!matchId) return

        loadMessages()
        loadContactStatus()

        const disconnect = connectChatWebSocket(
            matchId,
            (newMessage) => {
                setMessages(previous => {
                    if (previous.some(item => item.id === newMessage.id)) {
                        return previous
                    }

                    return [...previous, newMessage]
                })
            },
            (error) => {
                console.error('Chat connection error:', error)
            }
        )

        return () => {
            disconnect()
        }
    }, [matchId])

    useEffect(() => {
        bottomRef.current?.scrollIntoView({
            behavior: 'smooth'
        })
    }, [messages])

    const handleSendMessage = (event) => {
        event.preventDefault()

        const content = message.trim()

        if (!content) return

        if (content.length > 4000) {
            toast.error('Message cannot exceed 4000 characters')
            return
        }

        try {
            setSending(true)

            sendChatMessage(matchId, content)

            setMessage('')
        } catch (error) {
            console.error('Send message error:', error)
            toast.error(error.message || 'Unable to send message')
        } finally {
            setSending(false)
        }
    }

    const handleContactConsent = async () => {
        try {
            if (isDonor) {
                await chatService.giveDonorConsent(matchId)
            } else {
                await chatService.giveRequesterConsent(matchId)
            }

            toast.success('Your consent has been submitted')

            await loadContactStatus()
        } catch (error) {
            console.error('Contact consent error:', error)

            toast.error(
                error.response?.data?.message ||
                'Unable to update contact consent'
            )
        }
    }

    const mutualConsent = contactStatus?.mutualConsent === true

    const myConsent = isDonor
        ? contactStatus?.donorConsent
        : contactStatus?.requesterConsent

    if (loading) {
        return (
            <div className="p-8 text-center text-gray-500">
                Loading conversation...
            </div>
        )
    }

    return (
        <div className="max-w-4xl mx-auto p-4">

            <div className="bg-white rounded-2xl shadow-sm border overflow-hidden">

                {/* HEADER */}

                <div className="flex items-center gap-3 p-4 border-b">

                    <button
                        onClick={() => navigate(-1)}
                        className="p-2 rounded-lg hover:bg-gray-100"
                    >
                        <HiArrowLeft className="text-xl" />
                    </button>

                    <div>
                        <h2 className="font-bold text-lg text-gray-900">
                            Private Conversation
                        </h2>

                        <p className="text-xs text-green-600">
                            Authorized conversation
                        </p>
                    </div>

                </div>

                {/* MESSAGES */}

                <div className="h-[450px] overflow-y-auto p-4 bg-gray-50">

                    {messages.length === 0 ? (
                        <div className="h-full flex items-center justify-center text-gray-400">
                            No messages yet. Start the conversation.
                        </div>
                    ) : (
                        <div className="space-y-4">

                            {messages.map((item) => {
                                const isMine =
                                    item.senderId === user.id

                                return (
                                    <div
                                        key={item.id}
                                        className={`flex ${
                                            isMine
                                                ? 'justify-end'
                                                : 'justify-start'
                                        }`}
                                    >
                                        <div
                                            className={`max-w-[80%] rounded-2xl px-4 py-3 ${
                                                isMine
                                                    ? 'bg-red-600 text-white'
                                                    : 'bg-white border text-gray-800'
                                            }`}
                                        >

                                            <p className="text-xs font-semibold mb-1 opacity-75">
                                                {isMine
                                                    ? 'You'
                                                    : item.senderName}
                                            </p>

                                            <p className="break-words whitespace-pre-wrap">
                                                {item.content}
                                            </p>

                                            <p className="text-[10px] mt-2 opacity-70 text-right">
                                                {item.createdAt
                                                    ? new Date(item.createdAt).toLocaleString()
                                                    : ''}
                                            </p>

                                        </div>
                                    </div>
                                )
                            })}

                        </div>
                    )}

                    <div ref={bottomRef} />

                </div>

                {/* SEND MESSAGE */}

                <form
                    onSubmit={handleSendMessage}
                    className="flex gap-2 p-4 border-t"
                >

                    <input
                        type="text"
                        value={message}
                        onChange={(event) => setMessage(event.target.value)}
                        placeholder="Type your message..."
                        maxLength={4000}
                        className="flex-1 border rounded-xl px-4 py-3 outline-none focus:ring-2 focus:ring-red-400"
                    />

                    <button
                        type="submit"
                        disabled={!message.trim() || sending}
                        className="bg-red-600 text-white px-5 rounded-xl hover:bg-red-700 disabled:opacity-50"
                    >
                        <HiPaperAirplane className="text-xl" />
                    </button>

                </form>

                {/* CONTACT SHARING */}

                <div className="p-4 border-t bg-white">

                    <div className="flex items-center gap-2 mb-3">
                        <HiLockClosed className="text-gray-500" />

                        <h3 className="font-semibold text-gray-800">
                            Phone Number Sharing
                        </h3>
                    </div>

                    {!mutualConsent ? (
                        <>
                            <p className="text-sm text-gray-500 mb-3">
                                Phone numbers remain private until both participants give consent.
                            </p>

                            <button
                                onClick={handleContactConsent}
                                disabled={myConsent === true}
                                className="px-4 py-2 rounded-lg bg-blue-600 text-white hover:bg-blue-700 disabled:bg-gray-400"
                            >
                                {myConsent
                                    ? 'Consent Submitted'
                                    : 'I Agree to Share My Number'}
                            </button>
                        </>
                    ) : (
                        <div className="space-y-2 text-sm">
                            <p className="text-green-700 font-semibold">
                                Both participants have consented.
                            </p>

                            <p>
                                Donor phone: {contactStatus?.donorPhone || 'Not available'}
                            </p>

                            <p>
                                Requester phone: {contactStatus?.requesterPhone || 'Not available'}
                            </p>
                        </div>
                    )}

                </div>

            </div>

        </div>
    )
}

export default ChatPage
