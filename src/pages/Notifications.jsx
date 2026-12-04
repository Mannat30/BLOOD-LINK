import React, { useState, useEffect } from 'react'
import { useNavigate } from 'react-router-dom'
import { notificationService } from '../services/apiService'
import { toast } from 'react-toastify'

import {
  HiBell,
  HiArrowLeft,
  HiCheck,
  HiX,
  HiClock,
  HiRefresh,
  HiUser,
  HiOfficeBuilding
} from 'react-icons/hi'

const Notifications = () => {
  const [notifications, setNotifications] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [unreadCount, setUnreadCount] = useState(0)
  const [processingId, setProcessingId] = useState(null)

  const navigate = useNavigate()

  const user = (() => {
    try {
      return JSON.parse(localStorage.getItem('user') || '{}')
    } catch {
      return {}
    }
  })()

  const role = String(
      user?.role || user?.user?.role || ''
  ).replace(/^ROLE_/, '').toUpperCase()

  const isDonor = role === 'DONOR'
  const isHospital = role === 'HOSPITAL'
  const isPatient = role === 'PATIENT'

  // ==========================================
  // FETCH NOTIFICATIONS
  // ==========================================

  useEffect(() => {
    fetchNotifications()
  }, [])

  const fetchNotifications = async () => {
    setLoading(true)
    setError(null)

    try {
      const response =
          await notificationService.getAllNotifications()

      const data = Array.isArray(response.data)
          ? response.data
          : []

      setNotifications(data)

      setUnreadCount(
          data.filter(n => n.status === 'SENT').length
      )
    } catch (err) {
      console.error('Error fetching notifications:', err)

      setError(
          err.response?.data?.message ||
          'Failed to fetch notifications'
      )
    } finally {
      setLoading(false)
    }
  }

  // ==========================================
  // MARK AS READ
  // ==========================================

  const handleMarkAsRead = async (notificationId) => {
    try {
      setProcessingId(notificationId)

      await notificationService.markAsRead(notificationId)

      toast.success('Notification marked as read')

      await fetchNotifications()
    } catch (error) {
      console.error('Mark as read error:', error)

      toast.error(
          error.response?.data?.message ||
          'Failed to mark notification as read'
      )
    } finally {
      setProcessingId(null)
    }
  }

  // ==========================================
  // EXISTING DONOR ACCEPT
  // ==========================================

  const handleAcceptRequest = async (notificationId) => {
    if (!isDonor) return

    try {
      setProcessingId(notificationId)

      await notificationService.acceptRequest(notificationId)

      toast.success('Blood donation request accepted ❤️')

      await fetchNotifications()
    } catch (error) {
      console.error('Accept request error:', error)

      toast.error(
          error.response?.data?.message ||
          'Failed to accept request'
      )
    } finally {
      setProcessingId(null)
    }
  }

  // ==========================================
  // EXISTING DONOR REJECT
  // ==========================================

  const handleRejectRequest = async (notificationId) => {
    if (!isDonor) return

    const confirmed = window.confirm(
        'Are you sure you want to reject this blood donation request?'
    )

    if (!confirmed) return

    try {
      setProcessingId(notificationId)

      await notificationService.rejectRequest(notificationId)

      toast.success('Blood donation request rejected')

      await fetchNotifications()
    } catch (error) {
      console.error('Reject request error:', error)

      toast.error(
          error.response?.data?.message ||
          'Failed to reject request'
      )
    } finally {
      setProcessingId(null)
    }
  }

  // ==========================================
  // HOSPITAL ACCEPTS DONOR APPLICATION
  // ==========================================

  const handleAcceptApplication = async (notificationId) => {
    if (!isHospital) return

    try {
      setProcessingId(notificationId)

      await notificationService.acceptRequest(notificationId)

      toast.success(
          'Donor application accepted. You can now select this donor.'
      )

      await fetchNotifications()
    } catch (error) {
      console.error('Accept application error:', error)

      toast.error(
          error.response?.data?.message ||
          'Failed to accept donor application'
      )
    } finally {
      setProcessingId(null)
    }
  }

  // ==========================================
  // HOSPITAL REJECTS DONOR APPLICATION
  // ==========================================

  const handleRejectApplication = async (notificationId) => {
    if (!isHospital) return

    const confirmed = window.confirm(
        'Are you sure you want to reject this donor application?'
    )

    if (!confirmed) return

    try {
      setProcessingId(notificationId)

      await notificationService.rejectRequest(notificationId)

      toast.success('Donor application rejected')

      await fetchNotifications()
    } catch (error) {
      console.error('Reject application error:', error)

      toast.error(
          error.response?.data?.message ||
          'Failed to reject donor application'
      )
    } finally {
      setProcessingId(null)
    }
  }

  // ==========================================
  // HOSPITAL SELECTS ACCEPTED DONOR
  // ==========================================

  const handleSelectDonor = async (notification) => {
    if (!isHospital) return

    const matchId =
        notification?.donorMatch?.id ||
        notification?.donorMatch?.matchId

    if (!matchId) {
      toast.error('Donor match ID not found')
      console.error('Notification object:', notification)
      return
    }

    const confirmed = window.confirm(
        'Select this donor for your blood request? The donor will need to confirm.'
    )

    if (!confirmed) return

    try {
      setProcessingId(notification.id)

      await notificationService.selectDonorByHospital(matchId)

      toast.success(
          'Donor selected. Waiting for donor confirmation.'
      )

      await fetchNotifications()
    } catch (error) {
      console.error('Select donor error:', error)

      toast.error(
          error.response?.data?.message ||
          'Failed to select donor'
      )
    } finally {
      setProcessingId(null)
    }
  }

  // ==========================================
  // SELECTED DONOR CONFIRMS
  // ==========================================

  const handleConfirmSelection = async (notificationId) => {
    if (!isDonor) return

    try {
      setProcessingId(notificationId)

      await notificationService.confirmHospitalSelection(
          notificationId
      )

      toast.success(
          'You confirmed the hospital selection successfully!'
      )

      await fetchNotifications()
    } catch (error) {
      console.error('Confirm selection error:', error)

      toast.error(
          error.response?.data?.message ||
          'Failed to confirm hospital selection'
      )
    } finally {
      setProcessingId(null)
    }
  }

  // ==========================================
  // SELECTED DONOR DECLINES
  // ==========================================

  const handleDeclineSelection = async (notificationId) => {
    if (!isDonor) return

    const confirmed = window.confirm(
        'Are you sure you want to decline this hospital selection?'
    )

    if (!confirmed) return

    try {
      setProcessingId(notificationId)

      await notificationService.declineHospitalSelection(
          notificationId
      )

      toast.success(
          'You declined the selection. The hospital can select another donor.'
      )

      await fetchNotifications()
    } catch (error) {
      console.error('Decline selection error:', error)

      toast.error(
          error.response?.data?.message ||
          'Failed to decline hospital selection'
      )
    } finally {
      setProcessingId(null)
    }
  }

  // ==========================================
  // PATIENT-DONOR: DONOR CONFIRMS
  // ==========================================

  const handleConfirmPatientDonation = async (notificationId) => {
    if (!isDonor) return

    try {
      setProcessingId(notificationId)

      await notificationService.confirmPatientDonation(
          notificationId
      )

      toast.success(
          'You confirmed the donation successfully!'
      )

      await fetchNotifications()
    } catch (error) {
      console.error(
          'Patient donation confirmation error:',
          error
      )

      toast.error(
          error.response?.data?.message ||
          'Failed to confirm donation'
      )
    } finally {
      setProcessingId(null)
    }
  }

  // ==========================================
  // PATIENT-DONOR: DONOR DECLINES
  // ==========================================

  const handleDeclinePatientDonation = async (notificationId) => {
    if (!isDonor) return

    const confirmed = window.confirm(
        'Are you sure you want to decline this donation confirmation?'
    )

    if (!confirmed) return

    try {
      setProcessingId(notificationId)

      await notificationService.declinePatientDonation(
          notificationId
      )

      toast.success(
          'You declined the donation confirmation.'
      )

      await fetchNotifications()
    } catch (error) {
      console.error(
          'Patient donation decline error:',
          error
      )

      toast.error(
          error.response?.data?.message ||
          'Failed to decline donation'
      )
    } finally {
      setProcessingId(null)
    }
  }

  // ==========================================
  // ROLE DESCRIPTION
  // ==========================================

  const getDescription = () => {
    if (isDonor) {
      return 'Blood donation requests and confirmation updates.'
    }

    if (isHospital) {
      return 'Review donor applications and select a donor.'
    }

    if (isPatient) {
      return 'Updates about your blood requests and donor status.'
    }

    return 'Your BloodLink notifications and updates.'
  }

  // ==========================================
  // LOADING
  // ==========================================

  if (loading) {
    return (
        <div className="min-h-screen bg-gray-50 flex items-center justify-center">
          <div className="text-center">
            <HiRefresh className="animate-spin text-4xl text-red-600 mx-auto mb-4" />
            <p className="text-gray-500">
              Loading notifications...
            </p>
          </div>
        </div>
    )
  }

  // ==========================================
  // ERROR
  // ==========================================

  if (error) {
    return (
        <div className="min-h-screen bg-gray-50 flex items-center justify-center">
          <div className="bg-white rounded-xl shadow p-8 text-center max-w-md">
            <HiBell className="text-5xl text-red-300 mx-auto mb-4" />

            <h2 className="text-xl font-bold text-red-600 mb-2">
              Error Loading Notifications
            </h2>

            <p className="text-gray-600 mb-6">
              {error}
            </p>

            <button
                onClick={fetchNotifications}
                className="inline-flex items-center gap-2 px-6 py-3 bg-red-600 text-white rounded-lg hover:bg-red-700 transition"
            >
              <HiRefresh />
              Retry
            </button>
          </div>
        </div>
    )
  }

  // ==========================================
  // MAIN UI
  // ==========================================

  return (
      <div className="min-h-screen bg-gray-50">
        <div className="max-w-5xl mx-auto p-6">

          {/* HEADER */}

          <div className="flex justify-between items-center mb-8">
            <div className="flex items-center">
              <button
                  onClick={() => navigate('/dashboard')}
                  className="mr-4 p-3 rounded-lg bg-white shadow-sm text-gray-600 hover:text-red-600 hover:bg-red-50 transition"
              >
                <HiArrowLeft className="text-xl" />
              </button>

              <div>
                <div className="flex items-center gap-2">
                  <HiBell className="text-red-600 text-2xl" />

                  <h1 className="text-3xl font-bold text-gray-900">
                    Notifications
                  </h1>
                </div>

                <p className="text-gray-500 mt-1">
                  {getDescription()}
                </p>
              </div>
            </div>

            {unreadCount > 0 && (
                <span className="px-4 py-2 bg-red-600 text-white rounded-full text-sm font-medium">
              {unreadCount} Unread
            </span>
            )}
          </div>

          {/* NOTIFICATION LIST */}

          <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6">

            {notifications.length === 0 ? (
                <div className="text-center py-16">
                  <div className="w-20 h-20 bg-gray-100 rounded-full flex items-center justify-center mx-auto mb-5">
                    <HiBell className="text-4xl text-gray-300" />
                  </div>

                  <h2 className="text-xl font-bold text-gray-700 mb-2">
                    No Notifications
                  </h2>

                  <p className="text-gray-500">
                    You don't have any notifications yet.
                  </p>
                </div>
            ) : (
                <div className="space-y-4">

                  {notifications.map(notification => {
                    const notificationId = notification.id
                    const match = notification.donorMatch || {}

                    const applicationStatus =
                        match.applicationStatus

                    const confirmationStatus =
                        match.donorConfirmationStatus

                    const isSelected =
                        match.selectedByHospital === true

                    const isPending =
                        notification.status === 'SENT' ||
                        notification.status === 'READ'

                    const isProcessing =
                        processingId === notificationId

                    // ==========================================
                    // HOSPITAL-DONOR SELECTION
                    // ==========================================

                    const isSelectionNotification =
                        isSelected &&
                        confirmationStatus != null &&
                        confirmationStatus !== 'NOT_SELECTED'

                    const canConfirmSelection =
                        isDonor &&
                        isSelectionNotification &&
                        confirmationStatus === 'PENDING' &&
                        isPending

                    // ==========================================
                    // HOSPITAL APPLICATION ACTIONS
                    // ==========================================

                    const isHospitalApplication =
                        isHospital &&
                        match.id &&
                        applicationStatus != null

                    const canAcceptApplication =
                        isHospitalApplication &&
                        applicationStatus === 'PENDING' &&
                        isPending

                    const canSelectDonor =
                        isHospitalApplication &&
                        applicationStatus === 'ACCEPTED' &&
                        !isSelected &&
                        isPending

                    const canRejectApplication =
                        canAcceptApplication

                    // ==========================================
                    // PATIENT-DONOR CONFIRMATION
                    // ==========================================

                    const patientDonorConfirmationStatus =
                        match.patientDonorConfirmationStatus ||
                        'NOT_SELECTED'

                    const isPatientDonationConfirmation =
                        isDonor &&
                        notification.type === 'APPLICATION_CONFIRMED' &&
                        !isSelected

                    const canConfirmPatientDonation =
                        isPatientDonationConfirmation &&
                        patientDonorConfirmationStatus === 'NOT_SELECTED' &&
                        isPending

                    // ==========================================
                    // ORDINARY DONOR REQUEST ACTIONS
                    // ==========================================

                    const canRespondToOrdinaryRequest =
                        isDonor &&
                        notification.type === 'DONOR_REQUEST' &&
                        !isSelectionNotification &&
                        isPending

                    const status =
                        isSelectionNotification
                            ? confirmationStatus
                            : notification.status

                    return (
                        <div
                            key={notificationId}
                            className={`rounded-xl border p-5 transition ${
                                notification.status === 'SENT'
                                    ? 'border-red-200 bg-red-50/30'
                                    : 'border-gray-200 bg-white'
                            }`}
                        >

                          <div className="flex items-start gap-4">

                            {/* ICON */}

                            <div className="flex-shrink-0 w-12 h-12 rounded-full flex items-center justify-center bg-red-100">
                              {isHospital ? (
                                  <HiOfficeBuilding className="text-2xl text-blue-600" />
                              ) : (
                                  <HiBell className="text-2xl text-red-600" />
                              )}
                            </div>

                            {/* CONTENT */}

                            <div className="flex-1 min-w-0">

                              <div className="flex justify-between items-start gap-4 mb-2">
                                <h3 className="text-lg font-semibold text-gray-900">
                                  {notification.title || 'Blood Donation Update'}
                                </h3>

                                <span
                                    className={`px-3 py-1 text-xs font-medium rounded-full whitespace-nowrap ${getStatusBadgeColor(status)}`}
                                >
                            {formatStatus(status)}
                          </span>
                              </div>

                              <div className="text-gray-600 whitespace-pre-line leading-relaxed mb-4">
                                {notification.message || 'No message available.'}
                              </div>

                              {/* APPLICATION DETAILS FOR HOSPITAL */}

                              {isHospitalApplication && (
                                  <div className="mb-4 rounded-lg border border-blue-100 bg-blue-50 p-4">
                                    <div className="flex items-center gap-2 text-blue-800 font-semibold mb-2">
                                      <HiUser />
                                      Donor Application
                                    </div>

                                    <p className="text-sm text-blue-700">
                                      Application status: {formatStatus(applicationStatus)}
                                    </p>

                                    {match.donor?.bloodGroup && (
                                        <p className="text-sm text-blue-700 mt-1">
                                          Donor blood group: {match.donor.bloodGroup}
                                        </p>
                                    )}

                                    {match.donorMessage && (
                                        <p className="text-sm text-blue-700 mt-1">
                                          Donor message: {match.donorMessage}
                                        </p>
                                    )}
                                  </div>
                              )}

                              {/* DONOR SELECTION STATUS */}

                              {isSelectionNotification && isDonor && (
                                  <div className="mb-4 rounded-lg border border-purple-100 bg-purple-50 p-4">
                                    <p className="font-semibold text-purple-800">
                                      Hospital Selection
                                    </p>

                                    <p className="text-sm text-purple-700 mt-1">
                                      {confirmationStatus === 'PENDING' &&
                                          'The hospital selected you. Please confirm or decline.'}

                                      {confirmationStatus === 'CONFIRMED' &&
                                          'You confirmed this selection.'}

                                      {confirmationStatus === 'DECLINED' &&
                                          'You declined this selection.'}
                                    </p>
                                  </div>
                              )}

                              {/* PATIENT-DONOR CONFIRMATION STATUS */}

                              {isPatientDonationConfirmation && (
                                  <div className="mb-4 rounded-lg border border-green-100 bg-green-50 p-4">
                                    <p className="font-semibold text-green-800">
                                      Patient Donation Confirmation
                                    </p>

                                    <p className="text-sm text-green-700 mt-1">
                                      {patientDonorConfirmationStatus === 'NOT_SELECTED' &&
                                          'The patient has confirmed your application. Please confirm or decline the donation.'}

                                      {patientDonorConfirmationStatus === 'CONFIRMED' &&
                                          'You confirmed this donation.'}

                                      {patientDonorConfirmationStatus === 'DECLINED' &&
                                          'You declined this donation.'}
                                    </p>
                                  </div>
                              )}

                              {/* DATE */}

                              <div className="flex items-center gap-2 text-xs text-gray-400">
                                <HiClock />

                                <span>
                            {notification.createdAt
                                ? new Date(notification.createdAt).toLocaleString()
                                : 'Just now'}
                          </span>
                              </div>

                              {/* MARK AS READ */}

                              {notification.status === 'SENT' && (
                                  <div className="flex flex-wrap gap-3 mt-5">
                                    <button
                                        disabled={isProcessing}
                                        onClick={() => handleMarkAsRead(notificationId)}
                                        className="inline-flex items-center gap-2 px-4 py-2 bg-gray-100 text-gray-700 rounded-lg hover:bg-gray-200 disabled:opacity-50 transition"
                                    >
                                      <HiCheck />
                                      Mark as Read
                                    </button>
                                  </div>
                              )}

                              {/* HOSPITAL APPLICATION ACTIONS */}

                              {canAcceptApplication && (
                                  <div className="flex flex-wrap gap-3 mt-5">
                                    <button
                                        disabled={isProcessing}
                                        onClick={() => handleAcceptApplication(notificationId)}
                                        className="inline-flex items-center gap-2 px-5 py-2 bg-green-600 text-white rounded-lg hover:bg-green-700 disabled:opacity-50 transition"
                                    >
                                      {isProcessing
                                          ? <HiRefresh className="animate-spin" />
                                          : <HiCheck />
                                      }
                                      Accept Application
                                    </button>

                                    <button
                                        disabled={isProcessing}
                                        onClick={() => handleRejectApplication(notificationId)}
                                        className="inline-flex items-center gap-2 px-5 py-2 bg-red-600 text-white rounded-lg hover:bg-red-700 disabled:opacity-50 transition"
                                    >
                                      <HiX />
                                      Reject Application
                                    </button>
                                  </div>
                              )}

                              {/* HOSPITAL SELECT DONOR */}

                              {canSelectDonor && (
                                  <div className="mt-5">
                                    <button
                                        disabled={isProcessing}
                                        onClick={() => handleSelectDonor(notification)}
                                        className="inline-flex items-center gap-2 px-5 py-2.5 bg-blue-600 text-white rounded-lg hover:bg-blue-700 disabled:opacity-50 transition"
                                    >
                                      {isProcessing
                                          ? <HiRefresh className="animate-spin" />
                                          : <HiCheck />
                                      }
                                      Select This Donor
                                    </button>
                                  </div>
                              )}

                              {/* DONOR CONFIRM OR DECLINE HOSPITAL SELECTION */}

                              {canConfirmSelection && (
                                  <div className="flex flex-wrap gap-3 mt-5">
                                    <button
                                        disabled={isProcessing}
                                        onClick={() => handleConfirmSelection(notificationId)}
                                        className="inline-flex items-center gap-2 px-5 py-2 bg-green-600 text-white rounded-lg hover:bg-green-700 disabled:opacity-50 transition"
                                    >
                                      {isProcessing
                                          ? <HiRefresh className="animate-spin" />
                                          : <HiCheck />
                                      }
                                      Confirm Selection
                                    </button>

                                    <button
                                        disabled={isProcessing}
                                        onClick={() => handleDeclineSelection(notificationId)}
                                        className="inline-flex items-center gap-2 px-5 py-2 bg-red-600 text-white rounded-lg hover:bg-red-700 disabled:opacity-50 transition"
                                    >
                                      <HiX />
                                      Decline Selection
                                    </button>
                                  </div>
                              )}

                              {/* PATIENT-DONOR CONFIRM OR DECLINE */}

                              {canConfirmPatientDonation && (
                                  <div className="flex flex-wrap gap-3 mt-5">
                                    <button
                                        disabled={isProcessing}
                                        onClick={() => handleConfirmPatientDonation(notificationId)}
                                        className="inline-flex items-center gap-2 px-5 py-2 bg-green-600 text-white rounded-lg hover:bg-green-700 disabled:opacity-50 transition"
                                    >
                                      {isProcessing
                                          ? <HiRefresh className="animate-spin" />
                                          : <HiCheck />
                                      }
                                      Confirm Donation
                                    </button>

                                    <button
                                        disabled={isProcessing}
                                        onClick={() => handleDeclinePatientDonation(notificationId)}
                                        className="inline-flex items-center gap-2 px-5 py-2 bg-red-600 text-white rounded-lg hover:bg-red-700 disabled:opacity-50 transition"
                                    >
                                      <HiX />
                                      Decline Donation
                                    </button>
                                  </div>
                              )}

                              {/* EXISTING DONOR ACTIONS */}

                              {canRespondToOrdinaryRequest && (
                                  <div className="flex flex-wrap gap-3 mt-5">
                                    <button
                                        disabled={isProcessing}
                                        onClick={() => handleAcceptRequest(notificationId)}
                                        className="inline-flex items-center gap-2 px-5 py-2 bg-green-600 text-white rounded-lg hover:bg-green-700 disabled:opacity-50 transition"
                                    >
                                      <HiCheck />
                                      Accept Request
                                    </button>

                                    <button
                                        disabled={isProcessing}
                                        onClick={() => handleRejectRequest(notificationId)}
                                        className="inline-flex items-center gap-2 px-5 py-2 bg-red-600 text-white rounded-lg hover:bg-red-700 disabled:opacity-50 transition"
                                    >
                                      <HiX />
                                      Reject Request
                                    </button>
                                  </div>
                              )}

                              {/* HOSPITAL INFORMATION */}

                              {isHospital && !isHospitalApplication && (
                                  <div className="mt-4 rounded-lg bg-blue-50 border border-blue-100 p-3">
                                    <p className="text-sm text-blue-800">
                                      This notification is an update for your hospital.
                                    </p>
                                  </div>
                              )}

                              {/* PATIENT INFORMATION */}

                              {isPatient && (
                                  <div className="mt-4 rounded-lg bg-blue-50 border border-blue-100 p-3">
                                    <p className="text-sm text-blue-800">
                                      You can check your blood request status from your dashboard.
                                    </p>
                                  </div>
                              )}

                            </div>
                          </div>
                        </div>
                    )
                  })}

                </div>
            )}

          </div>
        </div>
      </div>
  )
}

// ==========================================
// STATUS BADGE
// ==========================================

const getStatusBadgeColor = (status) => {
  switch (status) {
    case 'SENT':
    case 'PENDING':
      return 'bg-blue-100 text-blue-800'

    case 'READ':
      return 'bg-gray-100 text-gray-700'

    case 'ACCEPTED':
    case 'CONFIRMED':
      return 'bg-green-100 text-green-800'

    case 'REJECTED':
    case 'DECLINED':
      return 'bg-red-100 text-red-800'

    default:
      return 'bg-gray-100 text-gray-700'
  }
}

const formatStatus = (status) => {
  if (!status) return 'Unknown'

  return String(status)
      .replace(/_/g, ' ')
      .toLowerCase()
      .replace(/\b\w/g, char => char.toUpperCase())
}

export default Notifications