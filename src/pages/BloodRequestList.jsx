import React, { useState, useEffect } from 'react'
import { useNavigate } from 'react-router-dom'

import {
  bloodRequestService,
  donorApplicationService
} from '../services/apiService'

import { toast } from 'react-toastify'

import {
  HiSearch,
  HiTrash,
  HiPlus,
  HiClock,
  HiExclamationCircle,
  HiUser,
  HiOfficeBuilding,
  HiHeart,
  HiArrowLeft,
  HiRefresh,
  HiFilter,
  HiX,
  HiEye,
  HiCheckCircle,
  HiShieldCheck
} from 'react-icons/hi'

// =====================================================
// BLOOD REQUEST LIST
// =====================================================

const BloodRequestList = () => {

  const [requests, setRequests] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  const [searchTerm, setSearchTerm] = useState('')
  const [filterStatus, setFilterStatus] = useState('all')
  const [filterPriority, setFilterPriority] = useState('all')

  // Donor application state
  const [selectedRequest, setSelectedRequest] = useState(null)
  const [applicationMessage, setApplicationMessage] = useState('')
  const [arrangementOffer, setArrangementOffer] = useState(false)
  const [applyingRequestId, setApplyingRequestId] = useState(null)
  const [appliedRequestIds, setAppliedRequestIds] = useState(new Set())

  const navigate = useNavigate()

  // =====================================================
  // LOGGED-IN USER
  // =====================================================

  const currentUser = (() => {
    try {
      return JSON.parse(localStorage.getItem('user') || '{}')
    } catch {
      return {}
    }
  })()

  const currentUserId =
      currentUser.userId ||
      currentUser.id ||
      currentUser.user?.id

  const currentRole = String(
      currentUser.role || currentUser.user?.role || ''
  ).replace(/^ROLE_/, '').toUpperCase()

  const isDonor = currentRole === 'DONOR'
  const isPatient = currentRole === 'PATIENT'

  // =====================================================
  // REQUEST HELPERS
  // =====================================================

  const getRequestId = (request) => {
    return request.id || request.requestId || request.bloodRequestId
  }

  const isRequestCreator = (request) => {
    const creatorId =
        request.patientId ||
        request.hospitalId ||
        request.createdById ||
        request.userId

    return creatorId && String(creatorId) === String(currentUserId)
  }

  const isAlreadyApplied = (request) => {
    const requestId = getRequestId(request)

    return (
        request.appliedByCurrentUser === true ||
        appliedRequestIds.has(String(requestId))
    )
  }

  const canApplyToRequest = (request) => {
    return (
        isDonor &&
        !isRequestCreator(request) &&
        ['PENDING', 'MATCHING'].includes(request.status) &&
        !isAlreadyApplied(request) &&
        typeof request.compatibleWithCurrentUser === 'boolean'
    )
  }

  // =====================================================
  // FETCH REQUESTS
  // =====================================================

  const fetchRequests = async () => {
    setLoading(true)
    setError(null)

    try {
      // Hospital should see all its requests.
      // Donors and patients continue to see pending requests.
      const response =
          currentRole === 'HOSPITAL'
              ? await bloodRequestService.getHospitalRequests()
              : await bloodRequestService.getPendingRequests()

      const data = Array.isArray(response.data)
          ? response.data
          : []

      setRequests(data)

      const appliedIds = new Set(
          data
              .filter(request => request.appliedByCurrentUser === true)
              .map(request => String(getRequestId(request)))
      )

      setAppliedRequestIds(appliedIds)

    } catch (err) {
      console.error('Error fetching requests:', err)

      setError(
          err.response?.data?.message ||
          'Failed to fetch blood requests'
      )
    } finally {
      setLoading(false)
    }
  }

  // =====================================================
  // LOAD REQUESTS WHEN PAGE OPENS
  // =====================================================

  useEffect(() => {
    fetchRequests()
  }, [])

  // =====================================================
  // CANCEL REQUEST - PATIENT ONLY
  // =====================================================

  const handleCancelRequest = async (request) => {

    const requestId = getRequestId(request)

    if (!isPatient || !isRequestCreator(request)) {
      toast.error('You can only cancel your own requests.')
      return
    }

    const confirmed = window.confirm(
        'Are you sure you want to cancel this blood request?'
    )

    if (!confirmed) return

    try {

      await bloodRequestService.cancelRequest(requestId)

      toast.success('Blood request cancelled successfully')

      await fetchRequests()

    } catch (err) {

      toast.error(
          err.response?.data?.message ||
          'Failed to cancel request'
      )
    }
  }

  // =====================================================
  // OPEN APPLICATION MODAL
  // =====================================================

  const handleApplyClick = (request) => {
    setSelectedRequest(request)
    setApplicationMessage('')
    setArrangementOffer(false)
  }

  // =====================================================
  // CLOSE APPLICATION MODAL
  // =====================================================

  const closeApplicationModal = () => {
    if (applyingRequestId) return

    setSelectedRequest(null)
    setApplicationMessage('')
    setArrangementOffer(false)
  }

  // =====================================================
  // APPLY FOR BLOOD REQUEST
  // =====================================================

  const handleApply = async (event) => {
    event.preventDefault()

    if (!selectedRequest) return

    const requestId = getRequestId(selectedRequest)
    const isCompatible = selectedRequest.compatibleWithCurrentUser === true

    // Incompatible donors may apply only by explicitly enabling
    // the arrangement offer.
    if (!isCompatible && !arrangementOffer) {
      toast.error('Enable Arrangement Offer before submitting.')
      return
    }

    try {
      setApplyingRequestId(requestId)

      await donorApplicationService.applyToRequest(
          requestId,
          {
            message: applicationMessage,
            arrangementOffer: !isCompatible && arrangementOffer
          }
      )

      toast.success('Application submitted successfully!')

      setAppliedRequestIds(previous => {
        const updated = new Set(previous)
        updated.add(String(requestId))
        return updated
      })

      setSelectedRequest(null)
      setApplicationMessage('')
      setArrangementOffer(false)

      await fetchRequests()

    } catch (err) {
      console.error('Error applying to request:', err)

      const backendMessage =
          err.response?.data?.message ||
          err.response?.data?.error ||
          ''

      const friendlyMessage = backendMessage.toLowerCase().includes('not compatible')
          ? 'Your blood group is not compatible. Enable Arrangement Offer to apply.'
          : backendMessage || 'Failed to submit application'

      toast.error(friendlyMessage)
    } finally {
      setApplyingRequestId(null)
    }
  }

  // =====================================================
  // FILTER REQUESTS
  // =====================================================

  const filteredRequests = requests.filter(request => {

    const search = searchTerm.toLowerCase()

    const matchesSearch =
        !search ||
        String(request.id || '').toLowerCase().includes(search) ||
        String(request.patientName || '').toLowerCase().includes(search) ||
        String(request.hospitalName || '').toLowerCase().includes(search) ||
        String(request.bloodGroup || '').toLowerCase().includes(search)

    const matchesStatus =
        filterStatus === 'all' ||
        String(request.status || '').toLowerCase() === filterStatus.toLowerCase()

    const matchesPriority =
        filterPriority === 'all' ||
        String(request.priority || '').toLowerCase() === filterPriority.toLowerCase()

    return matchesSearch && matchesStatus && matchesPriority
  })

  // =====================================================
  // STATUS COLOR
  // =====================================================

  const getStatusColor = (status) => {
    switch (String(status || '').toUpperCase()) {
      case 'PENDING':
        return 'bg-yellow-100 text-yellow-700'

      case 'MATCHING':
        return 'bg-blue-100 text-blue-700'

      case 'IN_PROGRESS':
        return 'bg-purple-100 text-purple-700'

      case 'ACCEPTED':
        return 'bg-green-100 text-green-700'

      case 'COMPLETED':
        return 'bg-green-100 text-green-700'

      case 'CANCELLED':
        return 'bg-gray-100 text-gray-700'

      default:
        return 'bg-gray-100 text-gray-700'
    }
  }

  // =====================================================
  // PRIORITY COLOR
  // =====================================================

  const getPriorityColor = (priority) => {
    switch (String(priority || '').toUpperCase()) {
      case 'CRITICAL':
        return 'bg-red-100 text-red-700'

      case 'HIGH':
        return 'bg-orange-100 text-orange-700'

      case 'MEDIUM':
        return 'bg-yellow-100 text-yellow-700'

      case 'LOW':
        return 'bg-green-100 text-green-700'

      default:
        return 'bg-gray-100 text-gray-700'
    }
  }

  // =====================================================
  // LOADING SCREEN
  // =====================================================

  if (loading) {
    return (
        <div className="flex min-h-[70vh] items-center justify-center">
          <div className="text-center">
            <div className="mx-auto mb-4 h-12 w-12 animate-spin rounded-full border-4 border-red-100 border-t-red-600"></div>

            <p className="text-gray-600">
              Loading blood requests...
            </p>
          </div>
        </div>
    )
  }

  // =====================================================
  // MAIN UI
  // =====================================================

  return (
      <div className="min-h-screen bg-gray-50 px-4 py-6 sm:px-6 lg:px-8">

        {/* PAGE HEADER */}

        <div className="mb-8 flex flex-col justify-between gap-4 sm:flex-row sm:items-center">

          <div>
            <div className="mb-2 flex items-center gap-2">
              <HiHeart className="text-xl text-red-600" />

              <span className="text-sm font-semibold uppercase tracking-wider text-red-600">
                BloodLink
              </span>
            </div>

            <h1 className="text-3xl font-bold text-gray-900">
              Blood Requests
            </h1>

            <p className="mt-2 text-gray-500">
              Track, search and manage blood requests.
            </p>
          </div>

          <div className="flex flex-wrap gap-3">

            <button
                onClick={() => navigate(-1)}
                className="rounded-lg border border-gray-200 bg-white p-3 text-gray-600 hover:bg-gray-50"
            >
              <HiArrowLeft className="text-xl" />
            </button>

            {(currentRole === 'HOSPITAL' || isPatient) && (
                <button
                    onClick={() => navigate('/blood-request/create')}
                    className="flex items-center gap-2 rounded-lg bg-red-600 px-5 py-3 font-semibold text-white shadow-sm hover:bg-red-700"
                >
                  <HiPlus />
                  New Request
                </button>
            )}

          </div>

        </div>

        {/* ERROR MESSAGE */}

        {error && (
            <div className="mb-6 flex items-center justify-between rounded-xl border border-red-200 bg-red-50 p-4">

              <div className="flex items-center gap-3">
                <HiExclamationCircle className="text-2xl text-red-600" />

                <p className="text-sm text-red-700">
                  {error}
                </p>
              </div>

              <button
                  onClick={fetchRequests}
                  className="rounded-lg bg-red-600 px-4 py-2 text-sm font-semibold text-white hover:bg-red-700"
              >
                Retry
              </button>

            </div>
        )}

        {/* STATISTICS */}

        <div className="mb-8 grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">

          <div className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
            <div className="mb-4 flex items-center justify-between">
              <div className="rounded-xl bg-red-50 p-3 text-red-600">
                <HiHeart className="text-xl" />
              </div>

              <span className="text-xs font-medium text-gray-400">
                TOTAL
              </span>
            </div>

            <h2 className="text-3xl font-bold text-gray-900">
              {requests.length}
            </h2>

            <p className="mt-1 text-sm text-gray-400">
              Blood requests
            </p>
          </div>

          <div className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
            <div className="mb-4 flex items-center justify-between">
              <div className="rounded-xl bg-yellow-50 p-3 text-yellow-600">
                <HiClock className="text-xl" />
              </div>

              <span className="text-xs font-medium text-gray-400">
                PENDING
              </span>
            </div>

            <h2 className="text-3xl font-bold text-gray-900">
              {requests.filter(r => r.status === 'PENDING').length}
            </h2>

            <p className="mt-1 text-sm text-gray-400">
              Awaiting action
            </p>
          </div>

          <div className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
            <div className="mb-4 flex items-center justify-between">
              <div className="rounded-xl bg-red-50 p-3 text-red-600">
                <HiExclamationCircle className="text-xl" />
              </div>

              <span className="text-xs font-medium text-gray-400">
                CRITICAL
              </span>
            </div>

            <h2 className="text-3xl font-bold text-gray-900">
              {requests.filter(r => r.priority === 'CRITICAL').length}
            </h2>

            <p className="mt-1 text-sm text-gray-400">
              Urgent requests
            </p>
          </div>

          <div className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
            <div className="mb-4 flex items-center justify-between">
              <div className="rounded-xl bg-green-50 p-3 text-green-600">
                <HiHeart className="text-xl" />
              </div>

              <span className="text-xs font-medium text-gray-400">
                ACCEPTED
              </span>
            </div>

            <h2 className="text-3xl font-bold text-gray-900">
              {requests.filter(r => r.status === 'ACCEPTED').length}
            </h2>

            <p className="mt-1 text-sm text-gray-400">
              Accepted requests
            </p>
          </div>

        </div>

        {/* SEARCH AND FILTERS */}

        <div className="mb-6 rounded-2xl border border-gray-100 bg-white p-4 shadow-sm">

          <div className="flex flex-col gap-3 lg:flex-row">

            <div className="relative flex-1">

              <HiSearch className="absolute left-4 top-1/2 -translate-y-1/2 text-xl text-gray-400" />

              <input
                  type="text"
                  placeholder="Search by patient, hospital, blood group or request ID..."
                  value={searchTerm}
                  onChange={e => setSearchTerm(e.target.value)}
                  className="w-full rounded-xl border border-gray-200 bg-gray-50 py-3 pl-12 pr-4 outline-none focus:border-red-400 focus:ring-2 focus:ring-red-100"
              />

            </div>

            <div className="flex flex-wrap items-center gap-3">

              <HiFilter className="text-gray-400" />

              <select
                  value={filterStatus}
                  onChange={e => setFilterStatus(e.target.value)}
                  className="rounded-xl border border-gray-200 bg-white px-4 py-3 text-sm outline-none focus:border-red-400"
              >
                <option value="all">All Statuses</option>
                <option value="PENDING">Pending</option>
                <option value="MATCHING">Matching</option>
                <option value="IN_PROGRESS">In Progress</option>
                <option value="ACCEPTED">Accepted</option>
                <option value="COMPLETED">Completed</option>
                <option value="CANCELLED">Cancelled</option>
              </select>

              <select
                  value={filterPriority}
                  onChange={e => setFilterPriority(e.target.value)}
                  className="rounded-xl border border-gray-200 bg-white px-4 py-3 text-sm outline-none focus:border-red-400"
              >
                <option value="all">All Priorities</option>
                <option value="CRITICAL">Critical</option>
                <option value="HIGH">High</option>
                <option value="MEDIUM">Medium</option>
                <option value="LOW">Low</option>
              </select>

            </div>

          </div>

        </div>

        {/* REQUEST TABLE */}

        <div className="overflow-hidden rounded-2xl border border-gray-100 bg-white shadow-sm">

          <div className="flex items-center justify-between border-b border-gray-100 px-6 py-5">

            <div>
              <h2 className="text-lg font-bold text-gray-900">
                All Requests
              </h2>

              <p className="mt-1 text-sm text-gray-400">
                {filteredRequests.length} request(s) found
              </p>
            </div>

            <button
                onClick={fetchRequests}
                className="rounded-lg p-2 text-gray-400 transition hover:bg-gray-100 hover:text-red-600"
                title="Refresh requests"
            >
              <HiRefresh className="text-xl" />
            </button>

          </div>

          {filteredRequests.length === 0 ? (

              <div className="px-6 py-16 text-center">

                <HiHeart className="mx-auto mb-4 text-5xl text-gray-200" />

                <h3 className="text-lg font-semibold text-gray-700">
                  No blood requests found
                </h3>

                <p className="mt-2 text-sm text-gray-400">
                  There are no requests matching your search or filters.
                </p>

                <button
                    onClick={() => {
                      setSearchTerm('')
                      setFilterStatus('all')
                      setFilterPriority('all')
                      fetchRequests()
                    }}
                    className="mt-5 rounded-lg bg-red-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-red-700"
                >
                  Refresh Requests
                </button>

              </div>

          ) : (

              <div className="overflow-x-auto">

                <table className="w-full min-w-[900px]">

                  <thead className="bg-gray-50">

                  <tr className="text-left text-xs font-semibold uppercase tracking-wider text-gray-400">

                    <th className="px-6 py-4">Request</th>
                    <th className="px-6 py-4">Patient</th>
                    <th className="px-6 py-4">Hospital</th>
                    <th className="px-6 py-4">Blood</th>
                    <th className="px-6 py-4">Priority</th>
                    <th className="px-6 py-4">Status</th>
                    <th className="px-6 py-4 text-right">Action</th>

                  </tr>

                  </thead>

                  <tbody className="divide-y divide-gray-100">

                  {filteredRequests.map((request, index) => {

                    const requestId = getRequestId(request)

                    return (

                        <tr
                            key={requestId || index}
                            className="transition hover:bg-gray-50"
                        >

                          {/* REQUEST */}

                          <td className="px-6 py-5">

                            <p className="font-semibold text-gray-800">
                              #{String(requestId || '').slice(0, 8)}
                            </p>

                            <p className="mt-1 text-xs text-gray-400">
                              {request.createdAt
                                  ? new Date(request.createdAt).toLocaleDateString()
                                  : 'Date unavailable'}
                            </p>

                          </td>

                          {/* PATIENT */}

                          <td className="px-6 py-5">

                            <div className="flex items-center gap-3">

                              <div className="rounded-lg bg-blue-50 p-2 text-blue-600">
                                <HiUser />
                              </div>

                              <span className="text-sm font-medium text-gray-700">
                                {request.patientName || 'N/A'}
                              </span>

                            </div>

                          </td>

                          {/* HOSPITAL */}

                          <td className="px-6 py-5">

                            <div className="flex items-center gap-3">

                              <div className="rounded-lg bg-purple-50 p-2 text-purple-600">
                                <HiOfficeBuilding />
                              </div>

                              <span className="text-sm font-medium text-gray-700">
                                {request.hospitalName || 'N/A'}
                              </span>

                            </div>

                          </td>

                          {/* BLOOD GROUP */}

                          <td className="px-6 py-5">

                            <div className="flex items-center gap-3">

                              <span className="rounded-xl bg-red-600 px-3 py-2 text-sm font-bold text-white">
                                {request.bloodGroup || 'N/A'}
                              </span>

                              <div>
                                <p className="text-sm font-semibold text-gray-700">
                                  {request.unitsRequired || request.units || 1} units
                                </p>

                                <p className="text-xs text-gray-400">
                                  {request.componentType || 'Blood'}
                                </p>

                                {isDonor && typeof request.compatibleWithCurrentUser === 'boolean' && (
                                    <span
                                        className={`mt-1 inline-flex rounded-full px-2 py-1 text-[10px] font-bold ${
                                            request.compatibleWithCurrentUser
                                                ? 'bg-emerald-100 text-emerald-700'
                                                : 'bg-red-100 text-red-700'
                                        }`}
                                    >
                                    {request.compatibleWithCurrentUser
                                        ? 'COMPATIBLE'
                                        : 'NOT COMPATIBLE'}
                                  </span>
                                )}
                              </div>

                            </div>

                          </td>

                          {/* PRIORITY */}

                          <td className="px-6 py-5">

                            <span className={`rounded-full px-3 py-1.5 text-xs font-semibold ${getPriorityColor(request.priority)}`}>
                              {request.priority || 'Normal'}
                            </span>

                          </td>

                          {/* STATUS */}

                          <td className="px-6 py-5">

                            <span className={`rounded-full px-3 py-1.5 text-xs font-semibold ${getStatusColor(request.status)}`}>
                              {String(request.status || 'UNKNOWN').replaceAll('_', ' ')}
                            </span>

                          </td>

                          {/* ACTION */}

                          <td className="px-6 py-5">

                            <div className="flex items-center justify-end gap-2">

                              <button
                                  onClick={() => navigate(`/blood-request/${requestId}`)}
                                  className="rounded-lg border border-gray-200 p-2 text-gray-500 transition hover:border-red-200 hover:bg-red-50 hover:text-red-600"
                                  title="View request"
                              >
                                <HiEye className="text-lg" />
                              </button>

                              {canApplyToRequest(request) && (

                                  <button
                                      onClick={() => handleApplyClick(request)}
                                      className="rounded-lg bg-red-600 px-3 py-2 text-xs font-semibold text-white hover:bg-red-700"
                                  >
                                    Apply
                                  </button>

                              )}

                              {isAlreadyApplied(request) && isDonor && (

                                  <span className="flex items-center gap-1 rounded-lg bg-green-50 px-3 py-2 text-xs font-semibold text-green-700">
                                    <HiCheckCircle />
                                    Applied
                                  </span>

                              )}

                              {isPatient && isRequestCreator(request) && (

                                  <button
                                      onClick={() => handleCancelRequest(request)}
                                      className="rounded-lg p-2 text-red-500 hover:bg-red-50"
                                      title="Cancel request"
                                  >
                                    <HiTrash />
                                  </button>

                              )}

                            </div>

                          </td>

                        </tr>

                    )
                  })}

                  </tbody>

                </table>

              </div>

          )}

        </div>

        {/* APPLICATION MODAL */}

        {selectedRequest && (

            <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">

              <div className="w-full max-w-lg rounded-2xl bg-white p-6 shadow-xl">

                <div className="mb-5 flex items-center justify-between">

                  <div>
                    <h2 className="text-xl font-bold text-gray-900">
                      Apply for Blood Request
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                      Request #{String(getRequestId(selectedRequest)).slice(0, 8)}
                    </p>
                  </div>

                  <button
                      onClick={closeApplicationModal}
                      disabled={!!applyingRequestId}
                      className="rounded-lg p-2 text-gray-400 hover:bg-gray-100"
                  >
                    <HiX className="text-xl" />
                  </button>

                </div>

                <div className="mb-5 rounded-xl bg-red-50 p-4">

                  <div className="flex items-center gap-3">

                    <div className="rounded-lg bg-red-600 p-3 text-white">
                      <HiHeart className="text-xl" />
                    </div>

                    <div>
                      <p className="font-bold text-red-700">
                        {selectedRequest.bloodGroup || 'Blood request'}
                      </p>

                      <p className="text-sm text-red-600">
                        {selectedRequest.unitsRequired || selectedRequest.units || 1} units required
                      </p>
                    </div>

                  </div>

                </div>

                {selectedRequest.compatibleWithCurrentUser === true ? (
                    <div className="mb-5 rounded-xl border border-emerald-200 bg-emerald-50 p-4">
                      <div className="flex items-center gap-2">
                        <HiCheckCircle className="text-xl text-emerald-600" />
                        <p className="text-sm font-bold text-emerald-800">
                          COMPATIBLE
                        </p>
                      </div>
                      <p className="mt-2 text-sm text-emerald-700">
                        Your blood group is compatible with this request. You can apply normally.
                      </p>
                    </div>
                ) : (
                    <div className="mb-5 rounded-xl border border-red-200 bg-red-50 p-4">
                      <div className="flex items-center gap-2">
                        <HiExclamationCircle className="text-xl text-red-600" />
                        <p className="text-sm font-bold text-red-800">
                          NOT COMPATIBLE
                        </p>
                      </div>
                      <p className="mt-2 text-sm text-red-700">
                        Your blood group is not compatible with this request. You cannot donate directly,
                        but you may offer to arrange another compatible donor.
                      </p>

                      <label className="mt-4 flex cursor-pointer items-start gap-3 rounded-lg border border-red-200 bg-white p-3">
                        <input
                            type="checkbox"
                            checked={arrangementOffer}
                            onChange={(e) => setArrangementOffer(e.target.checked)}
                            disabled={!!applyingRequestId}
                            className="mt-1 h-4 w-4 accent-red-600"
                        />
                        <span>
                        <span className="block text-sm font-semibold text-gray-800">
                          Enable Arrangement Offer
                        </span>
                        <span className="mt-1 block text-xs leading-5 text-gray-500">
                          I can help arrange another donor whose blood group is compatible.
                        </span>
                      </span>
                      </label>
                    </div>
                )}

                <form onSubmit={handleApply}>

                  <label className="mb-2 block text-sm font-semibold text-gray-700">
                    Message (Optional)
                  </label>

                  <textarea
                      value={applicationMessage}
                      onChange={e => setApplicationMessage(e.target.value)}
                      rows={4}
                      maxLength={500}
                      placeholder="Write a message to the patient or hospital..."
                      className="w-full rounded-xl border border-gray-200 p-3 outline-none focus:border-red-400 focus:ring-2 focus:ring-red-100"
                  />

                  <p className="mt-1 text-right text-xs text-gray-400">
                    {applicationMessage.length}/500
                  </p>

                  <div className="mt-6 flex justify-end gap-3">

                    <button
                        type="button"
                        onClick={closeApplicationModal}
                        disabled={!!applyingRequestId}
                        className="rounded-lg border border-gray-200 px-5 py-2.5 text-sm font-semibold text-gray-600 hover:bg-gray-50"
                    >
                      Cancel
                    </button>

                    <button
                        type="submit"
                        disabled={
                            !!applyingRequestId ||
                            (
                                selectedRequest.compatibleWithCurrentUser === false &&
                                !arrangementOffer
                            )
                        }
                        className="flex items-center gap-2 rounded-lg bg-red-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-red-700 disabled:cursor-not-allowed disabled:opacity-60"
                    >
                      {applyingRequestId
                          ? 'Submitting...'
                          : selectedRequest.compatibleWithCurrentUser === false && !arrangementOffer
                              ? 'Enable Arrangement Offer'
                              : 'Submit Application'}
                    </button>

                  </div>

                </form>

              </div>

            </div>

        )}

      </div>
  )
}

export default BloodRequestList