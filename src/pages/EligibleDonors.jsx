
import React, { useEffect, useState } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { matchingService } from '../services/apiService'
import { toast } from 'react-toastify'

import {
    HiArrowLeft,
    HiUser,
    HiRefresh,
    HiExclamation,
    HiLocationMarker,
    HiHeart,
    HiCheckCircle
} from 'react-icons/hi'

const EligibleDonors = () => {
    const { id } = useParams()
    const navigate = useNavigate()

    const [donors, setDonors] = useState([])
    const [loading, setLoading] = useState(true)

    useEffect(() => {
        if (id) {
            fetchEligibleDonors()
        } else {
            setLoading(false)
            setDonors([])
        }
    }, [id])

    const fetchEligibleDonors = async () => {
        setLoading(true)

        try {
            const response =
                await matchingService.findEligibleDonors(id)

            const data = Array.isArray(response.data)
                ? response.data
                : []

            setDonors(data)

            if (data.length === 0) {
                toast.info('No eligible donors found')
            }
        } catch (error) {
            console.error('Eligible donors error:', error)
            console.error('API response:', error.response?.data)

            toast.error(
                error.response?.data?.message ||
                'Failed to load eligible donors'
            )

            setDonors([])
        } finally {
            setLoading(false)
        }
    }

    if (loading) {
        return (
            <div className="min-h-screen flex items-center justify-center bg-gray-50">
                <div className="text-center">
                    <HiRefresh className="animate-spin text-4xl text-red-600 mx-auto mb-3" />
                    <p className="text-gray-600">
                        Finding eligible donors...
                    </p>
                </div>
            </div>
        )
    }

    return (
        <div className="min-h-screen bg-gray-50 p-4 md:p-8">
            <div className="max-w-5xl mx-auto">

                {/* HEADER */}

                <div className="flex items-center gap-4 mb-8">
                    <button
                        onClick={() => navigate(-1)}
                        className="p-3 bg-white rounded-lg shadow-sm hover:bg-gray-100"
                    >
                        <HiArrowLeft className="text-xl text-gray-700" />
                    </button>

                    <div>
                        <h1 className="text-2xl md:text-3xl font-bold text-gray-900">
                            Eligible Donors
                        </h1>

                        <p className="text-gray-500 mt-1">
                            Donors compatible with this blood request
                        </p>
                    </div>
                </div>

                {/* SUMMARY */}

                <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-5 mb-6">
                    <div className="flex items-center gap-3">
                        <div className="w-12 h-12 bg-red-100 rounded-full flex items-center justify-center">
                            <HiHeart className="text-red-600 text-2xl" />
                        </div>

                        <div>
                            <p className="text-gray-500 text-sm">
                                Total eligible donors
                            </p>

                            <h2 className="text-2xl font-bold text-gray-900">
                                {donors.length}
                            </h2>
                        </div>
                    </div>
                </div>

                {/* EMPTY STATE */}

                {donors.length === 0 ? (
                    <div className="bg-white rounded-xl shadow-sm p-10 text-center">
                        <HiExclamation className="text-5xl text-gray-300 mx-auto mb-4" />

                        <h2 className="text-xl font-semibold text-gray-800 mb-2">
                            No Eligible Donors Found
                        </h2>

                        <p className="text-gray-500 mb-6">
                            No donors currently match this blood request.
                        </p>

                        <button
                            onClick={fetchEligibleDonors}
                            className="px-5 py-2.5 bg-red-600 text-white rounded-lg hover:bg-red-700"
                        >
                            Try Again
                        </button>
                    </div>
                ) : (

                    /* DONOR LIST */

                    <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
                        {donors.map((donor, index) => {
                            const donorId = donor.id || donor.donorId || index

                            return (
                                <div
                                    key={donorId}
                                    className="bg-white rounded-xl shadow-sm border border-gray-100 p-5 hover:shadow-md transition"
                                >
                                    <div className="flex items-center justify-between mb-4">

                                        <div className="flex items-center gap-3">
                                            <div className="w-12 h-12 bg-red-50 rounded-full flex items-center justify-center">
                                                <HiUser className="text-red-600 text-2xl" />
                                            </div>

                                            <div>
                                                <h3 className="font-bold text-gray-900">
                                                    {donor.fullName ||
                                                        donor.name ||
                                                        donor.user?.name ||
                                                        'Donor'}
                                                </h3>

                                                <p className="text-sm text-gray-500">
                                                    Eligible Donor
                                                </p>
                                            </div>
                                        </div>

                                        <HiCheckCircle className="text-green-500 text-2xl" />
                                    </div>

                                    <div className="grid grid-cols-2 gap-3">

                                        <div className="bg-red-50 rounded-lg p-3">
                                            <p className="text-xs text-gray-500">
                                                Blood Group
                                            </p>

                                            <p className="font-bold text-red-700 text-lg">
                                                {donor.bloodGroup || 'N/A'}
                                            </p>
                                        </div>

                                        <div className="bg-gray-50 rounded-lg p-3">
                                            <p className="text-xs text-gray-500">
                                                Availability
                                            </p>

                                            <p className="font-semibold text-gray-800">
                                                {donor.available === true
                                                    ? 'Available'
                                                    : donor.available === false
                                                        ? 'Unavailable'
                                                        : 'Eligible'}
                                            </p>
                                        </div>

                                    </div>

                                    {(donor.distanceKm != null ||
                                        donor.distance != null) && (
                                        <div className="flex items-center gap-2 mt-4 text-sm text-gray-600">
                                            <HiLocationMarker className="text-red-500" />

                                            {donor.distanceKm ??
                                                donor.distance}{' '}
                                            km away
                                        </div>
                                    )}

                                </div>
                            )
                        })}
                    </div>
                )}

            </div>
        </div>
    )
}

export default EligibleDonors
