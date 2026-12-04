
import React, { useState, useEffect } from 'react'
import { useNavigate } from 'react-router-dom'

import {
  bloodRequestService,
  patientService,
  hospitalService
} from '../services/apiService'

import { toast } from 'react-toastify'

import {
  HiHeart,
  HiArrowLeft,
  HiShieldCheck,
  HiExclamation,
  HiClock,
  HiOfficeBuilding,
  HiUser,
  HiInformationCircle,
  HiCheck
} from 'react-icons/hi'

const BloodRequestForm = () => {
  const navigate = useNavigate()

  // LOGGED-IN USER
  const user = (() => {
    try {
      return JSON.parse(localStorage.getItem('user') || '{}')
    } catch {
      return {}
    }
  })()

  const userId = user.userId || user.id || user.user?.id

  const role = String(
      user.role || user.user?.role || ''
  ).replace(/^ROLE_/, '').toUpperCase()

  const isDonor = role === 'DONOR'
  const isPatient = role === 'PATIENT'
  const isHospital = role === 'HOSPITAL'

  const validRole = isDonor || isPatient || isHospital

  // FORM STATE
  const [formData, setFormData] = useState({
    patientId: '',
    hospitalId: '',
    bloodGroup: '',
    unitsRequired: '',
    emergencyType: '',
    priority: '',
    reason: '',
    requiredBefore: ''
  })

  const [loading, setLoading] = useState(false)
  const [patientLoading, setPatientLoading] = useState(isPatient)
  const [hospitalLoading, setHospitalLoading] = useState(true)

  const [hospitals, setHospitals] = useState([])
  const [patientName, setPatientName] = useState('')
  const [ownHospital, setOwnHospital] = useState(null)

  // PATIENT-ONLY MANUAL HOSPITAL ENTRY
  const [manualHospital, setManualHospital] = useState(false)

  const [manualHospitalDetails, setManualHospitalDetails] = useState({
    name: '',
    address: ''
  })

  // LOAD PATIENT AND HOSPITAL PROFILES
  useEffect(() => {
    if (!validRole) {
      toast.error('Invalid user role. Please login again.')
      setPatientLoading(false)
      setHospitalLoading(false)
      return
    }

    const fetchPatient = async () => {
      if (!isPatient) {
        setPatientLoading(false)
        return
      }

      try {
        if (!userId) {
          throw new Error('User ID not found. Please login again.')
        }

        const response = await patientService.getProfile(userId)
        const patient = response.data

        if (!patient?.id) {
          throw new Error('Patient profile not found.')
        }

        setFormData(prev => ({
          ...prev,
          patientId: patient.id
        }))

        setPatientName(
            patient.name ||
            patient.patientName ||
            user.name ||
            ''
        )
      } catch (error) {
        console.error('Patient profile error:', error)

        toast.error(
            error.response?.data?.message ||
            error.message ||
            'Unable to load patient profile'
        )
      } finally {
        setPatientLoading(false)
      }
    }

    const fetchHospitals = async () => {
      try {
        const response = await hospitalService.getAllHospitals()

        const hospitalList = Array.isArray(response.data)
            ? response.data
            : []

        setHospitals(hospitalList)

        // Keep existing Hospital Dashboard behavior.
        if (isHospital) {
          if (!userId) {
            throw new Error(
                'Hospital user ID not found. Please login again.'
            )
          }

          const matchedHospital = hospitalList.find(hospital => {
            const hospitalUserId =
                hospital.userId ||
                hospital.user?.id ||
                hospital.user?.userId

            return (
                hospitalUserId &&
                String(hospitalUserId) === String(userId)
            )
          })

          if (!matchedHospital) {
            console.error('Logged-in user ID:', userId)
            console.error('Hospitals returned by API:', hospitalList)

            throw new Error(
                'Your registered hospital was not found. Please check your hospital profile.'
            )
          }

          setOwnHospital(matchedHospital)

          setFormData(prev => ({
            ...prev,
            hospitalId: matchedHospital.id
          }))
        }
      } catch (error) {
        console.error('Hospital loading error:', error)

        toast.error(
            error.response?.data?.message ||
            error.message ||
            'Unable to load hospitals'
        )
      } finally {
        setHospitalLoading(false)
      }
    }

    fetchPatient()
    fetchHospitals()
  }, [])

  // FORM OPTIONS
  const bloodGroups = [
    { value: 'A_POSITIVE', label: 'A+' },
    { value: 'A_NEGATIVE', label: 'A-' },
    { value: 'B_POSITIVE', label: 'B+' },
    { value: 'B_NEGATIVE', label: 'B-' },
    { value: 'AB_POSITIVE', label: 'AB+' },
    { value: 'AB_NEGATIVE', label: 'AB-' },
    { value: 'O_POSITIVE', label: 'O+' },
    { value: 'O_NEGATIVE', label: 'O-' }
  ]

  const emergencyTypes = [
    { value: 'ACCIDENT', label: 'Accident' },
    { value: 'SURGERY', label: 'Surgery' },
    { value: 'DELIVERY', label: 'Delivery' },
    { value: 'THALASSEMIA', label: 'Thalassemia' },
    { value: 'CANCER', label: 'Cancer' },
    { value: 'ORGAN_TRANSPLANT', label: 'Organ Transplant' },
    { value: 'INTERNAL_BLEEDING', label: 'Internal Bleeding' },
    { value: 'DENGUE', label: 'Dengue' },
    { value: 'ANEMIA', label: 'Anemia' },
    { value: 'OTHER', label: 'Other' }
  ]

  const priorities = [
    {
      value: 'NORMAL',
      label: 'Normal',
      description: 'Blood is needed soon but is not immediately critical.'
    },
    {
      value: 'HIGH',
      label: 'High',
      description: 'Blood is needed urgently.'
    },
    {
      value: 'CRITICAL',
      label: 'Critical',
      description: 'Immediate attention is required.'
    }
  ]

  // HANDLE INPUT CHANGES
  const handleChange = e => {
    const { name, value } = e.target

    setFormData(prev => ({
      ...prev,
      [name]: value
    }))
  }

  // HANDLE HOSPITAL SELECTION
  const handleHospitalChange = e => {
    const value = e.target.value

    if (value === 'MANUAL') {
      setManualHospital(true)

      setFormData(prev => ({
        ...prev,
        hospitalId: ''
      }))

      return
    }

    setManualHospital(false)

    setManualHospitalDetails({
      name: '',
      address: ''
    })

    setFormData(prev => ({
      ...prev,
      hospitalId: value
    }))
  }

  // SUBMIT REQUEST
  const handleSubmit = async e => {
    e.preventDefault()

    if (!validRole) {
      toast.error('Invalid user role. Please login again.')
      return
    }

    // Manual hospital validation is only for Patients.
    if (isPatient && manualHospital) {
      if (!manualHospitalDetails.name.trim()) {
        toast.error('Please enter the hospital name.')
        return
      }

      if (!manualHospitalDetails.address.trim()) {
        toast.error('Please enter the hospital address.')
        return
      }
    } else if (!isHospital && !formData.hospitalId) {
      toast.error('Please select a hospital.')
      return
    }

    if (isHospital && !ownHospital) {
      toast.error('Your registered hospital profile was not found.')
      return
    }

    if (isPatient && !formData.patientId) {
      toast.error('Patient profile not loaded. Please check your profile.')
      return
    }

    if (!patientName.trim()) {
      toast.error('Please enter the patient name.')
      return
    }

    const units = Number(formData.unitsRequired)

    if (!Number.isInteger(units) || units < 1 || units > 10) {
      toast.error('Units required must be between 1 and 10.')
      return
    }

    if (!formData.bloodGroup) {
      toast.error('Please select a blood group.')
      return
    }

    if (!formData.emergencyType) {
      toast.error('Please select an emergency type.')
      return
    }

    if (!formData.priority) {
      toast.error('Please select a priority.')
      return
    }

    if (!formData.reason.trim()) {
      toast.error('Please enter the reason for the request.')
      return
    }

    if (!formData.requiredBefore) {
      toast.error('Please select the required date and time.')
      return
    }

    if (new Date(formData.requiredBefore) <= new Date()) {
      toast.error('Required time must be in the future.')
      return
    }

    setLoading(true)

    try {
      const requestData = {
        hospitalId: isPatient && manualHospital
            ? null
            : isHospital
                ? ownHospital.id
                : formData.hospitalId,

        manualHospitalName:
            isPatient && manualHospital
                ? manualHospitalDetails.name.trim()
                : null,

        manualHospitalAddress:
            isPatient && manualHospital
                ? manualHospitalDetails.address.trim()
                : null,

        patientName: patientName.trim(),
        bloodGroup: formData.bloodGroup,
        unitsRequired: units,
        emergencyType: formData.emergencyType,
        priority: formData.priority,
        reason: formData.reason.trim(),
        requiredBefore: formData.requiredBefore
      }

      console.log('Blood Request Payload:', requestData)

      await bloodRequestService.createRequest(requestData)

      toast.success('Blood request created successfully!')

      navigate('/blood-requests')
    } catch (error) {
      console.error('Blood request error:', error)
      console.error('Backend response:', error.response?.data)

      toast.error(
          error.response?.data?.message ||
          error.response?.data?.error ||
          'Failed to create blood request'
      )
    } finally {
      setLoading(false)
    }
  }

  // PRIORITY PREVIEW
  const selectedPriority = priorities.find(
      item => item.value === formData.priority
  )

  const getPriorityStyle = () => {
    switch (formData.priority) {
      case 'CRITICAL':
        return {
          container: 'border-red-200 bg-red-50',
          icon: 'bg-red-100 text-red-600',
          title: 'text-red-700',
          text: 'text-red-600'
        }

      case 'HIGH':
        return {
          container: 'border-orange-200 bg-orange-50',
          icon: 'bg-orange-100 text-orange-600',
          title: 'text-orange-700',
          text: 'text-orange-600'
        }

      default:
        return {
          container: 'border-blue-200 bg-blue-50',
          icon: 'bg-blue-100 text-blue-600',
          title: 'text-blue-700',
          text: 'text-blue-600'
        }
    }
  }

  const priorityStyle = getPriorityStyle()

  // MAIN UI
  return (
      <div className="mx-auto max-w-6xl">

        {/* HEADER */}
        <div className="mb-8 flex flex-col gap-5 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex items-start gap-4">
            <button
                type="button"
                onClick={() => navigate('/dashboard')}
                className="mt-1 flex h-10 w-10 shrink-0 items-center justify-center rounded-xl border border-slate-200 bg-white text-slate-500 shadow-sm hover:border-red-200 hover:bg-red-50 hover:text-red-600"
            >
              <HiArrowLeft className="text-xl" />
            </button>

            <div>
              <div className="flex items-center gap-2">
              <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-red-50">
                <HiHeart className="text-red-600" />
              </span>

                <span className="text-xs font-semibold uppercase tracking-wider text-red-500">
                BloodLink Emergency Services
              </span>
              </div>

              <h1 className="mt-2 text-2xl font-bold text-slate-900 sm:text-3xl">
                Create Blood Request
              </h1>

              <p className="mt-2 max-w-2xl text-sm leading-6 text-slate-500">
                Submit the details below so BloodLink can help connect
                your request with available blood resources.
              </p>
            </div>
          </div>

          <div className="hidden items-center gap-2 rounded-xl border border-emerald-100 bg-emerald-50 px-4 py-2.5 sm:flex">
            <HiShieldCheck className="text-lg text-emerald-600" />
            <span className="text-xs font-semibold text-emerald-700">
            Secure Request
          </span>
          </div>
        </div>

        {/* NOTICE */}
        <div className="mb-6 flex gap-4 rounded-2xl border border-red-100 bg-red-50 p-4">
          <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-red-100">
            <HiInformationCircle className="text-xl text-red-600" />
          </div>

          <div>
            <h3 className="text-sm font-semibold text-red-800">
              Please provide accurate information
            </h3>

            <p className="mt-1 text-xs leading-5 text-red-600">
              Blood group, required units, urgency and required time
              should be entered carefully.
            </p>
          </div>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">

            {/* MAIN FORM */}
            <div className="space-y-6 lg:col-span-2">

              {/* PATIENT AND HOSPITAL */}
              <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
                <div className="mb-6 flex items-center gap-3">
                  <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-blue-50">
                    <HiUser className="text-xl text-blue-600" />
                  </div>

                  <div>
                    <h2 className="font-bold text-slate-800">
                      Patient & Hospital
                    </h2>

                    <p className="text-xs text-slate-400">
                      Identify where the blood is required.
                    </p>
                  </div>
                </div>

                <div className="grid grid-cols-1 gap-5 sm:grid-cols-2">

                  {/* PATIENT NAME */}
                  <div>
                    <label
                        htmlFor="patientName"
                        className="mb-2 block text-sm font-semibold text-slate-700"
                    >
                      Patient Name
                    </label>

                    <input
                        id="patientName"
                        type="text"
                        value={
                          patientLoading
                              ? 'Loading patient profile...'
                              : patientName
                        }
                        onChange={e => {
                          if (isDonor || isHospital) {
                            setPatientName(e.target.value)
                          }
                        }}
                        readOnly={isPatient || patientLoading}
                        required
                        maxLength={100}
                        placeholder="Enter patient name"
                        className="w-full rounded-xl border border-slate-200 bg-slate-50 px-4 py-3 text-sm text-slate-800 outline-none focus:border-red-500 focus:bg-white"
                    />

                    <p className="mt-2 text-[11px] text-slate-400">
                      {isPatient
                          ? 'Patient name is loaded from your profile.'
                          : 'Enter the name of the person who needs blood.'}
                    </p>
                  </div>

                  {/* HOSPITAL */}
                  <div>
                    <label
                        htmlFor="hospitalId"
                        className="mb-2 block text-sm font-semibold text-slate-700"
                    >
                      Hospital / Clinic
                    </label>

                    <div className="relative">
                      <HiOfficeBuilding className="pointer-events-none absolute left-4 top-1/2 -translate-y-1/2 text-lg text-slate-400" />

                      {isHospital ? (
                          <input
                              type="text"
                              value={
                                hospitalLoading
                                    ? 'Loading hospital profile...'
                                    : ownHospital
                                        ? `${ownHospital.hospitalName} - ${ownHospital.city || ''}`
                                        : 'Your registered hospital not found'
                              }
                              readOnly
                              className="w-full rounded-xl border border-slate-200 bg-slate-50 py-3 pl-11 pr-4 text-sm text-slate-700 outline-none"
                          />
                      ) : (
                          <select
                              id="hospitalId"
                              name="hospitalId"
                              value={manualHospital ? 'MANUAL' : formData.hospitalId}
                              onChange={handleHospitalChange}
                              required={!manualHospital}
                              disabled={hospitalLoading}
                              className="w-full rounded-xl border border-slate-200 bg-slate-50 py-3 pl-11 pr-4 text-sm text-slate-700 outline-none focus:border-red-500 disabled:opacity-60"
                          >
                            <option value="">
                              {hospitalLoading
                                  ? 'Loading hospitals...'
                                  : hospitals.length === 0
                                      ? 'No hospitals available'
                                      : 'Select hospital'}
                            </option>

                            {hospitals.map(hospital => (
                                <option
                                    key={hospital.id}
                                    value={hospital.id}
                                >
                                  {hospital.hospitalName} - {hospital.city}
                                </option>
                            ))}

                            {isPatient && (
                                <option value="MANUAL">
                                  Hospital not listed? Enter manually
                                </option>
                            )}
                          </select>
                      )}
                    </div>

                    <p className="mt-2 text-[11px] text-slate-400">
                      {isHospital
                          ? 'Your registered hospital is selected automatically.'
                          : manualHospital
                              ? 'Enter the hospital where the patient is being treated.'
                              : 'Select the hospital where the patient is being treated.'}
                    </p>

                    {/* MANUAL HOSPITAL DETAILS - PATIENT ONLY */}
                    {isPatient && manualHospital && (
                        <div className="mt-4 space-y-4 rounded-xl border border-blue-200 bg-blue-50 p-4 sm:col-span-2">
                          <div>
                            <h3 className="text-sm font-bold text-blue-800">
                              Enter Hospital Details
                            </h3>

                            <p className="mt-1 text-xs text-blue-600">
                              This hospital is not registered on BloodLink.
                              Please provide its correct details.
                            </p>
                          </div>

                          <div>
                            <label
                                htmlFor="manualHospitalName"
                                className="mb-2 block text-sm font-semibold text-slate-700"
                            >
                              Hospital / Clinic Name
                            </label>

                            <input
                                id="manualHospitalName"
                                type="text"
                                maxLength={150}
                                required={manualHospital}
                                value={manualHospitalDetails.name}
                                onChange={e =>
                                    setManualHospitalDetails(prev => ({
                                      ...prev,
                                      name: e.target.value
                                    }))
                                }
                                placeholder="Enter hospital or clinic name"
                                className="w-full rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm outline-none focus:border-blue-500"
                            />
                          </div>

                          <div>
                            <label
                                htmlFor="manualHospitalAddress"
                                className="mb-2 block text-sm font-semibold text-slate-700"
                            >
                              Full Hospital Address
                            </label>

                            <textarea
                                id="manualHospitalAddress"
                                rows={3}
                                maxLength={500}
                                required={manualHospital}
                                value={manualHospitalDetails.address}
                                onChange={e =>
                                    setManualHospitalDetails(prev => ({
                                      ...prev,
                                      address: e.target.value
                                    }))
                                }
                                placeholder="Enter complete address, area, city, state and pincode"
                                className="w-full resize-none rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm outline-none focus:border-blue-500"
                            />
                          </div>
                        </div>
                    )}
                  </div>
                </div>

                {isHospital && !hospitalLoading && !ownHospital && (
                    <div className="mt-4 rounded-xl border border-red-200 bg-red-50 p-3 text-sm text-red-700">
                      Your hospital profile could not be matched with your login account.
                      Please check that the HospitalResponse includes the correct userId.
                    </div>
                )}
              </section>

              {/* BLOOD REQUIREMENT */}
              <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
                <div className="mb-6 flex items-center gap-3">
                  <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-red-50">
                    <HiHeart className="text-xl text-red-600" />
                  </div>

                  <div>
                    <h2 className="font-bold text-slate-800">
                      Blood Requirement
                    </h2>

                    <p className="text-xs text-slate-400">
                      Tell us exactly what type and quantity is needed.
                    </p>
                  </div>
                </div>

                <div className="grid grid-cols-1 gap-5 sm:grid-cols-2">

                  {/* BLOOD GROUP */}
                  <div>
                    <label
                        htmlFor="bloodGroup"
                        className="mb-2 block text-sm font-semibold text-slate-700"
                    >
                      Blood Group
                    </label>

                    <select
                        id="bloodGroup"
                        name="bloodGroup"
                        value={formData.bloodGroup}
                        onChange={handleChange}
                        required
                        className="w-full rounded-xl border border-slate-200 bg-slate-50 px-4 py-3 text-sm text-slate-700 outline-none focus:border-red-500"
                    >
                      <option value="">Select blood group</option>

                      {bloodGroups.map(group => (
                          <option key={group.value} value={group.value}>
                            {group.label}
                          </option>
                      ))}
                    </select>

                    {formData.bloodGroup && (
                        <div className="mt-3 flex items-center gap-3 rounded-xl bg-red-50 p-3">
                          <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-red-600 text-sm font-bold text-white">
                            {bloodGroups.find(
                                group => group.value === formData.bloodGroup
                            )?.label}
                          </div>

                          <div>
                            <p className="text-xs font-semibold text-red-700">
                              Requested blood group
                            </p>

                            <p className="text-xs text-red-500">
                              Please verify before submitting.
                            </p>
                          </div>
                        </div>
                    )}
                  </div>

                  {/* UNITS */}
                  <div>
                    <label
                        htmlFor="unitsRequired"
                        className="mb-2 block text-sm font-semibold text-slate-700"
                    >
                      Units Required
                    </label>

                    <input
                        id="unitsRequired"
                        type="number"
                        name="unitsRequired"
                        value={formData.unitsRequired}
                        onChange={handleChange}
                        required
                        min="1"
                        max="10"
                        placeholder="e.g. 2"
                        className="w-full rounded-xl border border-slate-200 bg-slate-50 px-4 py-3 text-sm text-slate-800 outline-none focus:border-red-500"
                    />

                    <p className="mt-2 text-[11px] text-slate-400">
                      Enter the number of blood units required (1–10).
                    </p>
                  </div>
                </div>
              </section>

              {/* EMERGENCY INFORMATION */}
              <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
                <div className="mb-6 flex items-center gap-3">
                  <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-orange-50">
                    <HiExclamation className="text-xl text-orange-600" />
                  </div>

                  <div>
                    <h2 className="font-bold text-slate-800">
                      Emergency Information
                    </h2>

                    <p className="text-xs text-slate-400">
                      Help us understand the urgency of this request.
                    </p>
                  </div>
                </div>

                <div className="grid grid-cols-1 gap-5 sm:grid-cols-2">

                  {/* EMERGENCY TYPE */}
                  <div>
                    <label
                        htmlFor="emergencyType"
                        className="mb-2 block text-sm font-semibold text-slate-700"
                    >
                      Emergency Type
                    </label>

                    <select
                        id="emergencyType"
                        name="emergencyType"
                        value={formData.emergencyType}
                        onChange={handleChange}
                        required
                        className="w-full rounded-xl border border-slate-200 bg-slate-50 px-4 py-3 text-sm text-slate-700 outline-none focus:border-red-500"
                    >
                      <option value="">Select emergency type</option>

                      {emergencyTypes.map(type => (
                          <option key={type.value} value={type.value}>
                            {type.label}
                          </option>
                      ))}
                    </select>
                  </div>

                  {/* PRIORITY */}
                  <div>
                    <label
                        htmlFor="priority"
                        className="mb-2 block text-sm font-semibold text-slate-700"
                    >
                      Priority
                    </label>

                    <select
                        id="priority"
                        name="priority"
                        value={formData.priority}
                        onChange={handleChange}
                        required
                        className="w-full rounded-xl border border-slate-200 bg-slate-50 px-4 py-3 text-sm text-slate-700 outline-none focus:border-red-500"
                    >
                      <option value="">Select priority</option>

                      {priorities.map(priority => (
                          <option key={priority.value} value={priority.value}>
                            {priority.label}
                          </option>
                      ))}
                    </select>
                  </div>
                </div>

                {/* PRIORITY PREVIEW */}
                {selectedPriority && (
                    <div className={`mt-5 flex gap-3 rounded-xl border p-4 ${priorityStyle.container}`}>
                      <div className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-xl ${priorityStyle.icon}`}>
                        <HiExclamation className="text-xl" />
                      </div>

                      <div>
                        <p className={`text-sm font-semibold ${priorityStyle.title}`}>
                          {selectedPriority.label} Priority
                        </p>

                        <p className={`mt-1 text-xs leading-5 ${priorityStyle.text}`}>
                          {selectedPriority.description}
                        </p>
                      </div>
                    </div>
                )}
              </section>

              {/* ADDITIONAL INFORMATION */}
              <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
                <div className="mb-6 flex items-center gap-3">
                  <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-violet-50">
                    <HiInformationCircle className="text-xl text-violet-600" />
                  </div>

                  <div>
                    <h2 className="font-bold text-slate-800">
                      Additional Information
                    </h2>

                    <p className="text-xs text-slate-400">
                      Provide context and the required deadline.
                    </p>
                  </div>
                </div>

                {/* REASON */}
                <div>
                  <label
                      htmlFor="reason"
                      className="mb-2 block text-sm font-semibold text-slate-700"
                  >
                    Reason for Request
                  </label>

                  <textarea
                      id="reason"
                      name="reason"
                      value={formData.reason}
                      onChange={handleChange}
                      required
                      rows={4}
                      placeholder="Briefly explain why blood is required..."
                      className="w-full resize-none rounded-xl border border-slate-200 bg-slate-50 px-4 py-3 text-sm leading-6 text-slate-800 outline-none focus:border-red-500"
                  />
                </div>

                {/* REQUIRED BEFORE */}
                <div className="mt-5">
                  <label
                      htmlFor="requiredBefore"
                      className="mb-2 flex items-center gap-2 text-sm font-semibold text-slate-700"
                  >
                    <HiClock className="text-slate-400" />
                    Required Before
                  </label>

                  <input
                      id="requiredBefore"
                      type="datetime-local"
                      name="requiredBefore"
                      value={formData.requiredBefore}
                      onChange={handleChange}
                      required
                      className="w-full rounded-xl border border-slate-200 bg-slate-50 px-4 py-3 text-sm text-slate-700 outline-none focus:border-red-500"
                  />

                  <p className="mt-2 text-[11px] text-slate-400">
                    Select the latest time by which blood is needed.
                  </p>
                </div>
              </section>
            </div>

            {/* RIGHT SUMMARY */}
            <aside className="lg:col-span-1">
              <div className="sticky top-6 space-y-5">

                {/* SUMMARY */}
                <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
                  <div className="bg-gradient-to-br from-red-600 to-rose-700 p-5 text-white">
                    <div className="flex items-center justify-between">
                      <div>
                        <p className="text-xs font-semibold uppercase tracking-wider text-red-100">
                          Request Summary
                        </p>

                        <h3 className="mt-1 text-xl font-bold">
                          Blood Request
                        </h3>
                      </div>

                      <HiHeart className="text-3xl text-white/80" />
                    </div>
                  </div>

                  <div className="space-y-4 p-5">
                    <div className="flex items-center justify-between">
                    <span className="text-xs text-slate-400">
                      Blood Group
                    </span>

                      <span className="rounded-lg bg-red-50 px-3 py-1.5 text-sm font-bold text-red-600">
                      {formData.bloodGroup
                          ? bloodGroups.find(
                              group => group.value === formData.bloodGroup
                          )?.label
                          : '--'}
                    </span>
                    </div>

                    <div className="flex items-center justify-between">
                    <span className="text-xs text-slate-400">
                      Units Required
                    </span>

                      <span className="text-sm font-bold text-slate-800">
                      {formData.unitsRequired || '--'}
                    </span>
                    </div>

                    <div className="flex items-center justify-between gap-3">
                    <span className="text-xs text-slate-400">
                      Emergency
                    </span>

                      <span className="text-right text-xs font-semibold text-slate-700">
                      {formData.emergencyType
                          ? emergencyTypes.find(
                              type => type.value === formData.emergencyType
                          )?.label
                          : '--'}
                    </span>
                    </div>

                    <div className="flex items-center justify-between">
                    <span className="text-xs text-slate-400">
                      Priority
                    </span>

                      <span className="text-xs font-semibold text-slate-700">
                      {formData.priority || '--'}
                    </span>
                    </div>

                    <div className="border-t border-slate-100 pt-4">
                      <div className="flex items-start gap-3">
                        <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-emerald-50">
                          <HiShieldCheck className="text-emerald-600" />
                        </div>

                        <p className="text-[11px] leading-5 text-slate-400">
                          Your request will be securely submitted to the BloodLink system.
                        </p>
                      </div>
                    </div>
                  </div>
                </div>

                {/* WHAT HAPPENS NEXT */}
                <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
                  <h3 className="text-sm font-bold text-slate-800">
                    What happens next?
                  </h3>

                  <div className="mt-4 space-y-4">
                    {[
                      'Submit request',
                      'Request processing',
                      'Find a match'
                    ].map((item, index) => (
                        <div key={item} className="flex gap-3">
                          <div className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-red-50 text-xs font-bold text-red-600">
                            {index + 1}
                          </div>

                          <div>
                            <p className="text-xs font-semibold text-slate-700">
                              {item}
                            </p>

                            <p className="mt-1 text-[11px] leading-5 text-slate-400">
                              {index === 0
                                  ? 'Your request is securely recorded.'
                                  : index === 1
                                      ? 'BloodLink processes the request.'
                                      : 'Potential resources can be identified.'}
                            </p>
                          </div>
                        </div>
                    ))}
                  </div>
                </div>
              </div>
            </aside>
          </div>

          {/* ACTIONS */}
          <div className="mt-8 flex flex-col-reverse gap-3 border-t border-slate-200 pt-6 sm:flex-row sm:justify-end">
            <button
                type="button"
                onClick={() => navigate('/dashboard')}
                disabled={loading}
                className="rounded-xl border border-slate-200 bg-white px-6 py-3 text-sm font-semibold text-slate-600 hover:bg-slate-50 disabled:opacity-50"
            >
              Cancel
            </button>

            <button
                type="submit"
                disabled={
                    loading ||
                    patientLoading ||
                    hospitalLoading ||
                    !validRole ||
                    (isPatient && !formData.patientId) ||
                    (isHospital && !ownHospital) ||
                    !patientName.trim()
                }
                className="flex items-center justify-center gap-2 rounded-xl bg-red-600 px-7 py-3 text-sm font-semibold text-white shadow-lg hover:bg-red-700 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {loading ? (
                  <>
                    <div className="h-5 w-5 animate-spin rounded-full border-2 border-white/30 border-t-white" />
                    Creating request...
                  </>
              ) : (
                  <>
                    <HiCheck className="text-lg" />
                    Create Blood Request
                  </>
              )}
            </button>
          </div>
        </form>
      </div>
  )
}

export default BloodRequestForm
