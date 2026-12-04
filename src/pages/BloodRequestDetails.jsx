import React, { useState, useEffect, useCallback } from 'react'
import { useParams, useNavigate } from 'react-router-dom'

import {
  bloodRequestService,
  matchingService,
  notificationService
} from '../services/apiService'

import { toast } from 'react-toastify'

import {
  HiHeart,
  HiArrowLeft,
  HiClock,
  HiCheckCircle,
  HiExclamation,
  HiUser,
  HiOfficeBuilding,
  HiTrash,
  HiRefresh,
  HiInformationCircle,
  HiLocationMarker,
  HiPaperAirplane,
  HiStar
} from 'react-icons/hi'

const BloodRequestDetails = () => {
  const { id } = useParams()
  const navigate = useNavigate()

  // LOGGED-IN USER AND ROLE

  const currentUser = (() => {
    try {
      return JSON.parse(localStorage.getItem('user') || '{}')
    } catch {
      return {}
    }
  })()

  const currentRole = String(
      currentUser.role || currentUser.user?.role || ''
  ).replace(/^ROLE_/, '').toUpperCase()

  const isDonor = currentRole === 'DONOR'
  const isPatient = currentRole === 'PATIENT'
  const isHospital = currentRole === 'HOSPITAL'

  const canFindDonors = isPatient || isHospital

  // STATES

  const [request, setRequest] = useState(null)
  const [loading, setLoading] = useState(true)

  const [donors, setDonors] = useState([])
  const [matching, setMatching] = useState(false)
  const [notificationLoading, setNotificationLoading] = useState(null)

  const [applications, setApplications] = useState([])
  const [applicationsLoading, setApplicationsLoading] = useState(false)
  const [applicationActionLoading, setApplicationActionLoading] = useState(null)

  // FETCH REQUEST

  const fetchRequest = useCallback(async () => {
    setLoading(true)

    try {
      const response = await bloodRequestService.getRequest(id)
      setRequest(response.data)
    } catch (error) {
      console.error('Error fetching request:', error)
      toast.error(
          error.response?.data?.message ||
          'Failed to fetch request details'
      )
    } finally {
      setLoading(false)
    }
  }, [id])

  useEffect(() => {
    fetchRequest()
  }, [fetchRequest])

  // FETCH ACTUAL DONOR APPLICATIONS

  const fetchApplications = useCallback(async () => {
    if (!canFindDonors || !id) return

    setApplicationsLoading(true)

    try {
      const response =
          await notificationService.getApplicationsForRequest(id)

      const result = Array.isArray(response.data)
          ? response.data
          : response.data?.applications || []

      const actualApplications = result.filter(application =>
          ['PENDING', 'ACCEPTED', 'REJECTED'].includes(
              application.applicationStatus
          )
      )

      setApplications(actualApplications)
    } catch (error) {
      console.error('Error fetching applications:', error)
      console.error('Application response:', error.response?.data)
      setApplications([])
    } finally {
      setApplicationsLoading(false)
    }
  }, [canFindDonors, id])

  useEffect(() => {
    fetchApplications()
  }, [fetchApplications])

  // FIND AND RANK DONORS

  const handleFindDonors = async () => {
    if (!canFindDonors) {
      toast.error('You are not allowed to find matching donors')
      return
    }

    setMatching(true)

    try {
      const eligibleResponse =
          await matchingService.findEligibleDonors(id)

      console.log('Eligible donors:', eligibleResponse.data)

      const rankedResponse =
          await matchingService.rankDonors(id)

      console.log('Ranked donors:', rankedResponse.data)

      const rankedDonors = Array.isArray(rankedResponse.data)
          ? rankedResponse.data
          : []

      setDonors(rankedDonors)

      if (rankedDonors.length === 0) {
        toast.info('No eligible donors found')
      } else {
        toast.success(`${rankedDonors.length} donor(s) matched`)
      }

    } catch (error) {
      console.error('Error finding matching donors:', error)

      console.error(
          'Backend response:',
          JSON.stringify(error.response?.data, null, 2)
      )

      console.error(
          'HTTP status:',
          error.response?.status
      )

      console.error(
          'Request URL:',
          error.config?.url
      )

      toast.error(
          error.response?.data?.message ||
          'Failed to find matching donors'
      )

    } finally {
      setMatching(false)
    }
  }

  // NOTIFY ONLY SELECTED DONOR

  const handleSendNotification = async (match) => {
    if (!canFindDonors) {
      toast.error('You are not allowed to notify donors')
      return
    }

    const matchId = match?.matchId

    if (!matchId) {
      toast.error('Donor match ID not found')
      return
    }

    if (match.notificationSent === true) {
      toast.info('Notification has already been sent to this donor')
      return
    }

    const confirmed = window.confirm(
        `Send notification to ${match.donorName || 'this donor'}?`
    )

    if (!confirmed) return

    setNotificationLoading(matchId)

    try {
      const response =
          await matchingService.notifySelectedDonor(matchId)

      console.log('Notification success:', response.data)

      toast.success('Notification sent to selected donor')

      setDonors(previous =>
          previous.map(item =>
              item.matchId === matchId
                  ? { ...item, notificationSent: true }
                  : item
          )
      )

    } catch (error) {
      console.error('Notification error:', error)
      console.error('Response:', error.response?.data)

      toast.error(
          error.response?.data?.message ||
          'Failed to send notification'
      )

    } finally {
      setNotificationLoading(null)
    }
  }

  // ACCEPT DONOR APPLICATION

  const handleAcceptApplication = async (application) => {
    const notificationId = application?.notificationId

    if (!notificationId) {
      toast.error('Application notification ID not found')
      return
    }

    const confirmed = window.confirm(
        `Accept ${application.donorName || 'this donor'}'s application?`
    )

    if (!confirmed) return

    setApplicationActionLoading(application.matchId)

    try {
      await notificationService.acceptRequest(notificationId)

      toast.success('Donor application accepted')

      await Promise.all([
        fetchApplications(),
        fetchRequest()
      ])

    } catch (error) {
      console.error('Accept application error:', error)
      console.error('Response:', error.response?.data)

      toast.error(
          error.response?.data?.message ||
          'Failed to accept donor application'
      )

    } finally {
      setApplicationActionLoading(null)
    }
  }

  // REJECT DONOR APPLICATION

  const handleRejectApplication = async (application) => {
    const notificationId = application?.notificationId

    if (!notificationId) {
      toast.error('Application notification ID not found')
      return
    }

    const confirmed = window.confirm(
        `Reject ${application.donorName || 'this donor'}'s application?`
    )

    if (!confirmed) return

    setApplicationActionLoading(application.matchId)

    try {
      await notificationService.rejectRequest(notificationId)

      toast.success('Donor application rejected')

      await Promise.all([
        fetchApplications(),
        fetchRequest()
      ])

    } catch (error) {
      console.error('Reject application error:', error)
      console.error('Response:', error.response?.data)

      toast.error(
          error.response?.data?.message ||
          'Failed to reject donor application'
      )

    } finally {
      setApplicationActionLoading(null)
    }
  }

  // HOSPITAL SELECTS AN ACCEPTED DONOR

  const handleHospitalSelectDonor = async (application) => {
    if (!isHospital) {
      toast.error('Only hospitals can select a donor')
      return
    }

    if (application.applicationStatus !== 'ACCEPTED') {
      toast.error('Only accepted applications can be selected')
      return
    }

    const confirmed = window.confirm(
        `Select ${application.donorName || 'this donor'} for this request?`
    )

    if (!confirmed) return

    setApplicationActionLoading(application.matchId)

    try {
      await notificationService.selectDonorByHospital(
          application.matchId
      )

      toast.success(
          'Donor selected. Waiting for donor confirmation.'
      )

      await Promise.all([
        fetchApplications(),
        fetchRequest()
      ])

    } catch (error) {
      console.error('Hospital donor selection error:', error)
      console.error('Response:', error.response?.data)

      toast.error(
          error.response?.data?.message ||
          'Failed to select donor'
      )

    } finally {
      setApplicationActionLoading(null)
    }
  }

  // PATIENT FINAL CONFIRMATION

  const handlePatientFinalConfirm = async (application) => {
    if (!isPatient) {
      toast.error('Only patients can perform final confirmation')
      return
    }

    if (application.applicationStatus !== 'ACCEPTED') {
      toast.error('Only accepted applications can be confirmed')
      return
    }

    const confirmed = window.confirm(
        `Confirm ${application.donorName || 'this donor'} for your request?`
    )

    if (!confirmed) return

    setApplicationActionLoading(application.matchId)

    try {
      await notificationService.finalConfirmApplication(
          application.matchId
      )

      toast.success('Donor finally confirmed')

      await Promise.all([
        fetchApplications(),
        fetchRequest()
      ])

    } catch (error) {
      console.error('Final confirmation error:', error)
      console.error('Response:', error.response?.data)

      toast.error(
          error.response?.data?.message ||
          'Failed to confirm donor'
      )

    } finally {
      setApplicationActionLoading(null)
    }
  }

  // CANCEL REQUEST

  const handleCancelRequest = async () => {
    if (!isPatient) {
      toast.error('Only patients can cancel their requests')
      return
    }

    const confirmed = window.confirm(
        'Are you sure you want to cancel this blood request?'
    )

    if (!confirmed) return

    try {
      await bloodRequestService.cancelRequest(id)

      toast.success('Blood request cancelled successfully')
      navigate('/blood-requests')

    } catch (error) {
      console.error('Cancel request error:', error)

      toast.error(
          error.response?.data?.message ||
          'Failed to cancel request'
      )
    }
  }

  // FORMAT BLOOD GROUP

  const formatBloodGroup = (bloodGroup) => {
    const groups = {
      A_POSITIVE: 'A+',
      A_NEGATIVE: 'A-',
      B_POSITIVE: 'B+',
      B_NEGATIVE: 'B-',
      AB_POSITIVE: 'AB+',
      AB_NEGATIVE: 'AB-',
      O_POSITIVE: 'O+',
      O_NEGATIVE: 'O-'
    }

    return groups[bloodGroup] || bloodGroup || '--'
  }

  // FORMAT TEXT

  const formatText = (value) => {
    if (!value) return '--'

    return String(value)
        .replace(/_/g, ' ')
        .toLowerCase()
        .replace(/\b\w/g, char => char.toUpperCase())
  }

  // APPLICATION STATUS STYLE

  const getApplicationStatusStyle = (status) => {
    switch (status) {
      case 'PENDING':
        return 'bg-amber-50 text-amber-700 border-amber-200'

      case 'ACCEPTED':
        return 'bg-emerald-50 text-emerald-700 border-emerald-200'

      case 'REJECTED':
        return 'bg-red-50 text-red-700 border-red-200'

      default:
        return 'bg-slate-50 text-slate-600 border-slate-200'
    }
  }

  // REQUEST STATUS CONFIGURATION

  const getStatusConfig = (status) => {
    switch (status) {
      case 'PENDING':
        return {
          label: 'Pending',
          bg: 'bg-amber-50',
          text: 'text-amber-700',
          border: 'border-amber-200',
          icon: HiClock,
          dot: 'bg-amber-500'
        }

      case 'MATCHING':
        return {
          label: 'Matching',
          bg: 'bg-blue-50',
          text: 'text-blue-700',
          border: 'border-blue-200',
          icon: HiRefresh,
          dot: 'bg-blue-500'
        }

      case 'ACCEPTED':
        return {
          label: 'Accepted',
          bg: 'bg-emerald-50',
          text: 'text-emerald-700',
          border: 'border-emerald-200',
          icon: HiCheckCircle,
          dot: 'bg-emerald-500'
        }

      case 'IN_PROGRESS':
        return {
          label: 'In Progress',
          bg: 'bg-violet-50',
          text: 'text-violet-700',
          border: 'border-violet-200',
          icon: HiRefresh,
          dot: 'bg-violet-500'
        }

      case 'FULFILLED':
      case 'COMPLETED':
        return {
          label: 'Completed',
          bg: 'bg-green-50',
          text: 'text-green-700',
          border: 'border-green-200',
          icon: HiCheckCircle,
          dot: 'bg-green-500'
        }

      case 'CANCELLED':
        return {
          label: 'Cancelled',
          bg: 'bg-red-50',
          text: 'text-red-700',
          border: 'border-red-200',
          icon: HiTrash,
          dot: 'bg-red-500'
        }

      case 'EXPIRED':
        return {
          label: 'Expired',
          bg: 'bg-slate-100',
          text: 'text-slate-600',
          border: 'border-slate-200',
          icon: HiInformationCircle,
          dot: 'bg-slate-400'
        }

      default:
        return {
          label: formatText(status),
          bg: 'bg-slate-50',
          text: 'text-slate-700',
          border: 'border-slate-200',
          icon: HiInformationCircle,
          dot: 'bg-slate-500'
        }
    }
  }

  // LOADING

  if (loading) {
    return (
        <div className="flex min-h-screen items-center justify-center">
          <div className="flex flex-col items-center gap-3">
            <HiRefresh className="animate-spin text-4xl text-red-600" />
            <p className="text-sm text-slate-500">
              Loading request...
            </p>
          </div>
        </div>
    )
  }

  // REQUEST NOT FOUND

  if (!request) {
    return (
        <div className="flex min-h-screen items-center justify-center">
          <div className="text-center">
            <HiExclamation className="mx-auto mb-3 text-5xl text-red-500" />

            <h2 className="text-xl font-bold text-slate-800">
              Blood Request Not Found
            </h2>

            <button
                onClick={() => navigate('/blood-requests')}
                className="mt-5 rounded-xl bg-red-600 px-5 py-3 text-sm font-semibold text-white"
            >
              Back to Requests
            </button>
          </div>
        </div>
    )
  }

  const statusConfig = getStatusConfig(request.status)
  const StatusIcon = statusConfig.icon

  const requestIsOpen =
      request.status === 'PENDING' ||
      request.status === 'MATCHING'

  return (
      <div className="min-h-screen bg-slate-50">
        <div className="mx-auto max-w-7xl px-4 py-6 sm:px-6 lg:px-8">

          {/* BACK BUTTON */}

          <button
              onClick={() => navigate('/blood-requests')}
              className="mb-6 flex items-center gap-2 text-sm font-semibold text-slate-600 hover:text-red-600"
          >
            <HiArrowLeft />
            Back to Blood Requests
          </button>

          {/* HEADER */}

          <div className="mb-6 rounded-2xl border border-red-100 bg-white p-6 shadow-sm">
            <div className="flex flex-col gap-5 md:flex-row md:items-center md:justify-between">
              <div>
                <p className="text-xs font-bold uppercase tracking-wider text-red-500">
                  Blood Request
                </p>

                <h1 className="mt-1 text-2xl font-bold text-slate-800">
                  Request Details
                </h1>

                <p className="mt-1 text-sm text-slate-400">
                  Request ID: {request.requestId || id}
                </p>
              </div>

              <div
                  className={`flex items-center gap-2 rounded-full border px-4 py-2 ${statusConfig.bg} ${statusConfig.text} ${statusConfig.border}`}
              >
              <span
                  className={`h-2.5 w-2.5 rounded-full ${statusConfig.dot}`}
              />

                <StatusIcon />

                <span className="text-sm font-bold">
                {statusConfig.label}
              </span>
              </div>
            </div>
          </div>

          {/* REQUEST INFORMATION */}

          <div className="mb-6 grid gap-6 lg:grid-cols-2">

            {/* BLOOD INFORMATION */}

            <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
              <div className="mb-6 flex items-center gap-3">
                <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-red-50">
                  <HiHeart className="text-xl text-red-600" />
                </div>

                <div>
                  <h2 className="font-bold text-slate-800">
                    Blood Information
                  </h2>

                  <p className="text-xs text-slate-400">
                    Required blood details
                  </p>
                </div>
              </div>

              <div className="grid grid-cols-2 gap-4">
                <div className="rounded-xl bg-red-50 p-4">
                  <p className="text-xs font-semibold text-slate-500">
                    Blood Group
                  </p>

                  <p className="mt-1 text-2xl font-bold text-red-600">
                    {formatBloodGroup(request.bloodGroup)}
                  </p>
                </div>

                <div className="rounded-xl bg-slate-50 p-4">
                  <p className="text-xs font-semibold text-slate-500">
                    Units Required
                  </p>

                  <p className="mt-1 text-2xl font-bold text-slate-800">
                    {request.unitsRequired ?? '--'}
                  </p>
                </div>

                <div className="rounded-xl bg-slate-50 p-4">
                  <p className="text-xs font-semibold text-slate-500">
                    Priority
                  </p>

                  <p className="mt-1 font-bold text-slate-800">
                    {formatText(request.priority)}
                  </p>
                </div>

                <div className="rounded-xl bg-slate-50 p-4">
                  <p className="text-xs font-semibold text-slate-500">
                    Emergency Type
                  </p>

                  <p className="mt-1 font-bold text-slate-800">
                    {formatText(request.emergencyType)}
                  </p>
                </div>
              </div>

              {request.reason && (
                  <div className="mt-4 rounded-xl bg-slate-50 p-4">
                    <p className="text-xs font-semibold text-slate-500">
                      Reason
                    </p>

                    <p className="mt-1 text-sm text-slate-700">
                      {request.reason}
                    </p>
                  </div>
              )}

              {request.requiredBefore && (
                  <div className="mt-4 flex items-center gap-2 text-sm text-slate-500">
                    <HiClock className="text-red-500" />
                    Required before:

                    <span className="font-semibold text-slate-700">
                  {new Date(request.requiredBefore).toLocaleString()}
                </span>
                  </div>
              )}
            </section>

            {/* HOSPITAL AND PATIENT INFORMATION */}

            <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
              <div className="mb-6 flex items-center gap-3">
                <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-blue-50">
                  <HiOfficeBuilding className="text-xl text-blue-600" />
                </div>

                <div>
                  <h2 className="font-bold text-slate-800">
                    Request Information
                  </h2>

                  <p className="text-xs text-slate-400">
                    Patient and hospital details
                  </p>
                </div>
              </div>

              <div className="space-y-5">
                <div className="flex items-start gap-3">
                  <HiUser className="mt-1 text-slate-400" />

                  <div>
                    <p className="text-xs font-semibold text-slate-400">
                      Patient Name
                    </p>

                    <p className="mt-1 font-bold text-slate-800">
                      {request.patientName || '--'}
                    </p>
                  </div>
                </div>

                <div className="flex items-start gap-3">
                  <HiOfficeBuilding className="mt-1 text-blue-500" />

                  <div>
                    <p className="text-xs font-semibold text-slate-400">
                      Hospital
                    </p>

                    <p className="mt-1 font-bold text-slate-800">
                      {request.hospitalName || '--'}
                    </p>
                  </div>
                </div>

                <div className="flex items-start gap-3">
                  <HiLocationMarker className="mt-1 text-red-500" />

                  <div>
                    <p className="text-xs font-semibold text-slate-400">
                      Location
                    </p>

                    <p className="mt-1 text-sm text-slate-700">
                      Not provided by current response DTO
                    </p>
                  </div>
                </div>

                <div className="rounded-xl border border-blue-100 bg-blue-50 p-4">
                  <div className="flex items-start gap-2">
                    <HiInformationCircle className="mt-0.5 shrink-0 text-blue-600" />

                    <p className="text-xs leading-5 text-blue-700">
                      Hospital address and contact information are not included
                      in the current BloodResponse DTO.
                    </p>
                  </div>
                </div>
              </div>
            </section>
          </div>

          {/* FIND ELIGIBLE DONORS */}

          {canFindDonors && (
              <section className="mb-6 rounded-2xl border border-red-100 bg-white p-5 shadow-sm sm:p-6">
                <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
                  <div className="flex items-center gap-3">
                    <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-red-50">
                      <HiUser className="text-xl text-red-600" />
                    </div>

                    <div>
                      <h2 className="font-bold text-slate-800">
                        Find Eligible Donors
                      </h2>

                      <p className="text-xs text-slate-400">
                        Find and rank donors suitable for this blood request.
                      </p>
                    </div>
                  </div>

                  <button
                      onClick={handleFindDonors}
                      disabled={matching}
                      className="flex items-center justify-center gap-2 rounded-xl bg-red-600 px-5 py-3 text-sm font-semibold text-white shadow-md shadow-red-600/20 transition hover:bg-red-700 disabled:cursor-not-allowed disabled:opacity-60"
                  >
                    {matching ? (
                        <>
                          <HiRefresh className="animate-spin" />
                          Finding Donors...
                        </>
                    ) : (
                        <>
                          <HiRefresh />
                          Find Matching Donors
                        </>
                    )}
                  </button>
                </div>
              </section>
          )}

          {/* RANKED DONOR RESULTS */}

          {canFindDonors && donors.length > 0 && (
              <section className="mb-6 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
                <div className="mb-6 flex items-center justify-between">
                  <div>
                    <h2 className="font-bold text-slate-800">
                      Ranked Donors
                    </h2>

                    <p className="mt-1 text-xs text-slate-400">
                      Donors ranked according to BloodLink matching criteria.
                    </p>
                  </div>

                  <span className="rounded-full bg-red-50 px-3 py-1 text-xs font-bold text-red-600">
                {donors.length} Found
              </span>
                </div>

                <div className="space-y-4">
                  {donors.map((match, index) => {
                    const matchId = match?.matchId

                    const donorName =
                        match?.donorName || `Donor ${index + 1}`

                    const bloodGroup = match?.bloodGroup
                    const distance = match?.distanceKm

                    const score =
                        match?.finalScore ??
                        match?.compatibilityScore ??
                        match?.bloodLinkScore

                    const notificationSent =
                        match?.notificationSent === true

                    const isSending =
                        notificationLoading === matchId

                    return (
                        <div
                            key={matchId || match?.donorId || index}
                            className="rounded-2xl border border-slate-100 bg-slate-50 p-4 transition hover:border-red-100 hover:bg-white hover:shadow-sm"
                        >
                          <div className="flex flex-col gap-4 lg:flex-row lg:items-center lg:justify-between">
                            <div className="flex items-center gap-4">
                              <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-red-100">
                                <HiUser className="text-xl text-red-600" />
                              </div>

                              <div>
                                <h3 className="font-bold text-slate-800">
                                  {donorName}
                                </h3>

                                <div className="mt-1 flex flex-wrap items-center gap-2">
                            <span className="rounded-full bg-red-100 px-2.5 py-1 text-xs font-bold text-red-600">
                              {formatBloodGroup(bloodGroup)}
                            </span>

                                  {distance !== undefined &&
                                      distance !== null && (
                                          <span className="flex items-center gap-1 text-xs text-slate-500">
                                  <HiLocationMarker />
                                            {Number(distance).toFixed(2)} km
                                </span>
                                      )}
                                </div>
                              </div>
                            </div>

                            <div className="flex items-center gap-5">
                              <div className="text-center">
                                <div className="flex items-center justify-center gap-1">
                                  <HiStar className="text-amber-500" />

                                  <span className="text-lg font-bold text-slate-800">
                              {score !== undefined && score !== null
                                  ? Number(score).toFixed(1)
                                  : '--'}
                            </span>
                                </div>

                                <p className="text-[10px] font-semibold uppercase tracking-wide text-slate-400">
                                  Score
                                </p>
                              </div>

                              <button
                                  onClick={() => handleSendNotification(match)}
                                  disabled={
                                      !matchId ||
                                      notificationSent ||
                                      isSending
                                  }
                                  className="flex items-center justify-center gap-2 rounded-xl bg-red-600 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-red-700 disabled:cursor-not-allowed disabled:bg-slate-300"
                              >
                                {isSending ? (
                                    <>
                                      <HiRefresh className="animate-spin" />
                                      Sending...
                                    </>
                                ) : notificationSent ? (
                                    <>
                                      <HiCheckCircle />
                                      Sent
                                    </>
                                ) : (
                                    <>
                                      <HiPaperAirplane />
                                      Select & Notify
                                    </>
                                )}
                              </button>
                            </div>
                          </div>
                        </div>
                    )
                  })}
                </div>
              </section>
          )}

          {/* ACTUAL DONOR APPLICATIONS */}

          {canFindDonors && (
              <section className="mb-6 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
                <div className="mb-6 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                  <div>
                    <h2 className="text-lg font-bold text-slate-800">
                      Donor Applications
                    </h2>

                    <p className="mt-1 text-xs text-slate-400">
                      People who have actually applied for this blood request.
                    </p>
                  </div>

                  <div className="flex items-center gap-3">
                <span className="rounded-full bg-blue-50 px-3 py-1 text-xs font-bold text-blue-700">
                  {applications.length} Applications
                </span>

                    <button
                        onClick={fetchApplications}
                        disabled={applicationsLoading}
                        className="flex items-center gap-2 rounded-xl border border-slate-200 px-3 py-2 text-sm font-semibold text-slate-600 hover:bg-slate-50 disabled:opacity-50"
                    >
                      <HiRefresh className={applicationsLoading ? 'animate-spin' : ''} />
                      Refresh
                    </button>
                  </div>
                </div>

                {applicationsLoading ? (
                    <div className="flex items-center justify-center py-10">
                      <HiRefresh className="animate-spin text-2xl text-red-600" />

                      <span className="ml-3 text-sm text-slate-500">
                  Loading applications...
                </span>
                    </div>
                ) : applications.length === 0 ? (
                    <div className="rounded-xl border border-dashed border-slate-200 bg-slate-50 px-4 py-10 text-center">
                      <HiUser className="mx-auto mb-3 text-3xl text-slate-300" />

                      <h3 className="font-semibold text-slate-700">
                        No donor applications yet
                      </h3>

                      <p className="mt-1 text-sm text-slate-400">
                        Actual donor applications will appear here when donors apply.
                      </p>
                    </div>
                ) : (
                    <div className="space-y-4">
                      {applications.map((application, index) => {
                        const matchId = application.matchId

                        const isPending =
                            application.applicationStatus === 'PENDING'

                        const isAccepted =
                            application.applicationStatus === 'ACCEPTED'

                        const isRejected =
                            application.applicationStatus === 'REJECTED'

                        const isSelected =
                            application.selectedByHospital === true

                        const confirmationStatus =
                            application.donorConfirmationStatus

                        const isActionLoading =
                            applicationActionLoading === matchId

                        return (
                            <div
                                key={matchId || index}
                                className="rounded-2xl border border-slate-200 bg-slate-50 p-4"
                            >
                              <div className="flex flex-col gap-4 lg:flex-row lg:items-center lg:justify-between">
                                <div className="flex items-start gap-4">
                                  <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-blue-100">
                                    <HiUser className="text-xl text-blue-600" />
                                  </div>

                                  <div>
                                    <h3 className="font-bold text-slate-800">
                                      {application.donorName || `Donor ${index + 1}`}
                                    </h3>

                                    <div className="mt-2 flex flex-wrap items-center gap-2">
                              <span className="rounded-full bg-red-100 px-2.5 py-1 text-xs font-bold text-red-600">
                                {formatBloodGroup(application.bloodGroup)}
                              </span>

                                      <span className="rounded-full bg-slate-200 px-2.5 py-1 text-xs font-semibold text-slate-600">
                                {application.city || '--'}
                                        {application.state ? `, ${application.state}` : ''}
                              </span>

                                      <span
                                          className={`rounded-full border px-2.5 py-1 text-xs font-bold ${getApplicationStatusStyle(application.applicationStatus)}`}
                                      >
                                {formatText(application.applicationStatus)}
                              </span>
                                    </div>

                                    {application.donorMessage && (
                                        <p className="mt-3 max-w-xl text-sm text-slate-600">
                                <span className="font-semibold">
                                  Donor message:
                                </span>{' '}
                                          {application.donorMessage}
                                        </p>
                                    )}

                                    {application.arrangementOffer && (
                                        <p className="mt-2 text-xs font-semibold text-blue-600">
                                          Donor has offered an alternative arrangement.
                                        </p>
                                    )}

                                    {isSelected && (
                                        <div className="mt-3 rounded-lg border border-blue-200 bg-blue-50 p-3">
                                          <p className="text-sm font-semibold text-blue-800">
                                            Selected by hospital
                                          </p>

                                          <p className="mt-1 text-xs text-blue-700">
                                            Donor confirmation: {formatText(confirmationStatus)}
                                          </p>
                                        </div>
                                    )}
                                  </div>
                                </div>

                                {/* APPLICATION ACTIONS */}

                                <div className="flex flex-wrap items-center gap-2">
                                  {isPending && requestIsOpen && (
                                      <>
                                        <button
                                            onClick={() => handleAcceptApplication(application)}
                                            disabled={isActionLoading}
                                            className="flex items-center gap-2 rounded-xl bg-emerald-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-emerald-700 disabled:cursor-not-allowed disabled:opacity-50"
                                        >
                                          {isActionLoading ? (
                                              <HiRefresh className="animate-spin" />
                                          ) : (
                                              <HiCheckCircle />
                                          )}
                                          Accept
                                        </button>

                                        <button
                                            onClick={() => handleRejectApplication(application)}
                                            disabled={isActionLoading}
                                            className="flex items-center gap-2 rounded-xl border border-red-200 bg-white px-4 py-2.5 text-sm font-semibold text-red-600 hover:bg-red-50 disabled:cursor-not-allowed disabled:opacity-50"
                                        >
                                          <HiTrash />
                                          Reject
                                        </button>
                                      </>
                                  )}

                                  {/* HOSPITAL SELECTION */}

                                  {isHospital &&
                                      isAccepted &&
                                      !isSelected &&
                                      requestIsOpen && (
                                          <button
                                              onClick={() => handleHospitalSelectDonor(application)}
                                              disabled={isActionLoading}
                                              className="flex items-center gap-2 rounded-xl bg-blue-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-50"
                                          >
                                            {isActionLoading ? (
                                                <HiRefresh className="animate-spin" />
                                            ) : (
                                                <HiCheckCircle />
                                            )}
                                            Select Donor
                                          </button>
                                      )}

                                  {/* PATIENT FINAL CONFIRMATION */}

                                  {isPatient &&
                                      isAccepted &&
                                      !application.finalConfirmed &&
                                      requestIsOpen && (
                                          <button
                                              onClick={() => handlePatientFinalConfirm(application)}
                                              disabled={isActionLoading}
                                              className="flex items-center gap-2 rounded-xl bg-emerald-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-emerald-700 disabled:cursor-not-allowed disabled:opacity-50"
                                          >
                                            {isActionLoading ? (
                                                <HiRefresh className="animate-spin" />
                                            ) : (
                                                <HiCheckCircle />
                                            )}
                                            Final Confirm
                                          </button>
                                      )}

                                  {application.finalConfirmed && (
                                      <>
                              <span className="rounded-xl bg-emerald-100 px-3 py-2 text-xs font-bold text-emerald-700">
                                Finally Confirmed
                              </span>

                                        {isPatient && application.matchId && (
                                            <button
                                                onClick={() => navigate(`/chat/${application.matchId}`)}
                                                className="rounded-xl bg-blue-600 px-4 py-2 text-sm font-semibold text-white transition hover:bg-blue-700"
                                            >
                                              Open Private Chat
                                            </button>
                                        )}
                                      </>
                                  )}

                                  {isSelected && confirmationStatus === 'PENDING' && (
                                      <span className="rounded-xl bg-amber-100 px-3 py-2 text-xs font-bold text-amber-700">
                              Waiting for donor confirmation
                            </span>
                                  )}

                                  {isSelected && confirmationStatus === 'CONFIRMED' && (
                                      <span className="rounded-xl bg-emerald-100 px-3 py-2 text-xs font-bold text-emerald-700">
                              Donor Confirmed
                            </span>
                                  )}

                                  {isSelected && confirmationStatus === 'DECLINED' && (
                                      <span className="rounded-xl bg-red-100 px-3 py-2 text-xs font-bold text-red-700">
                              Donor Declined
                            </span>
                                  )}

                                  {isRejected && (
                                      <span className="text-xs font-semibold text-red-600">
                              Application rejected
                            </span>
                                  )}
                                </div>
                              </div>
                            </div>
                        )
                      })}
                    </div>
                )}
              </section>
          )}

          {/* CANCEL REQUEST */}

          {isPatient &&
              request.status !== 'CANCELLED' &&
              request.status !== 'FULFILLED' &&
              request.status !== 'COMPLETED' && (
                  <div className="flex justify-end">
                    <button
                        onClick={handleCancelRequest}
                        className="flex items-center gap-2 rounded-xl border border-red-200 px-5 py-3 text-sm font-semibold text-red-600 transition hover:bg-red-50"
                    >
                      <HiTrash />
                      Cancel Request
                    </button>
                  </div>
              )}

        </div>
      </div>
  )
}

export default BloodRequestDetails