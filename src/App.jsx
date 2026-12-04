
import React from 'react'
import {
    BrowserRouter as Router,
    Routes,
    Route,
    Navigate
} from 'react-router-dom'

import Layout from './components/Layout.jsx'

import Login from './pages/Login.jsx'
import Registration from './pages/Registration.jsx'

import AdminDashboard from './pages/AdminDashboard.jsx'
import DonorDashboard from './pages/DonorDashboard.jsx'
import PatientDashboard from './pages/PatientDashboard.jsx'
import HospitalDashboard from './pages/HospitalDashboard.jsx'
import BloodBankDashboard from './pages/BloodBankDashboard.jsx'

import DonorProfile from './pages/DonorProfile.jsx'
import PatientProfile from './pages/PatientProfile.jsx'
import HospitalProfile from './pages/HospitalProfile.jsx'

import DonationHistory from './pages/DonationHistory.jsx'
import DonorRanking from './pages/DonorRanking.jsx'
import EligibleDonors from './pages/EligibleDonors.jsx'

import BloodRequestForm from './pages/BloodRequestForm.jsx'
import BloodRequestList from './pages/BloodRequestList.jsx'
import BloodRequestDetails from './pages/BloodRequestDetails.jsx'

import BloodAllocation from './pages/BloodAllocation.jsx'
import Notifications from './pages/Notifications.jsx'
import ChatPage from './pages/ChatPage.jsx'

const AuthRedirect = () => {
    return <Login />
}

const ProtectedRoute = ({ children }) => {
    const token = localStorage.getItem('token')

    if (!token) {
        return <Navigate to="/" replace />
    }

    return children
}

const RoleDashboard = () => {
    const user = JSON.parse(
        localStorage.getItem('user') || '{}'
    )

    const role = user?.role

    switch (role) {
        case 'ADMIN':
            return <AdminDashboard />

        case 'DONOR':
            return <DonorDashboard />

        case 'PATIENT':
            return <PatientDashboard />

        case 'HOSPITAL':
            return <HospitalDashboard user={user} />

        case 'BLOOD_BANK':
            return <BloodBankDashboard />

        default:
            return <Navigate to="/" replace />
    }
}

const ProfileRedirect = () => {
    const user = JSON.parse(
        localStorage.getItem('user') || '{}'
    )

    switch (user?.role) {
        case 'DONOR':
            return <Navigate to="/donor-profile" replace />

        case 'PATIENT':
            return <Navigate to="/patient-profile" replace />

        case 'HOSPITAL':
            return <Navigate to="/hospital-profile" replace />

        default:
            return <Navigate to="/dashboard" replace />
    }
}

const AppRoutes = () => {
    return (
        <Layout>
            <Routes>
                <Route
                    path="/dashboard"
                    element={<RoleDashboard />}
                />

                <Route
                    path="/settings"
                    element={<ProfileRedirect />}
                />

                <Route
                    path="/donor-profile"
                    element={<DonorProfile />}
                />

                <Route
                    path="/patient-profile"
                    element={<PatientProfile />}
                />

                <Route
                    path="/hospital-profile"
                    element={<HospitalProfile />}
                />

                <Route
                    path="/donation-history"
                    element={<DonationHistory />}
                />

                <Route
                    path="/donor-ranking"
                    element={<DonorRanking />}
                />

                <Route
                    path="/eligible-donors"
                    element={<EligibleDonors />}
                />

                <Route
                    path="/blood-request/create"
                    element={<BloodRequestForm />}
                />

                <Route
                    path="/blood-request"
                    element={<BloodRequestForm />}
                />

                <Route
                    path="/blood-requests"
                    element={<BloodRequestList />}
                />

                <Route
                    path="/blood-request/:id"
                    element={<BloodRequestDetails />}
                />

                <Route
                    path="/blood-allocation"
                    element={<BloodAllocation />}
                />

                <Route
                    path="/notifications"
                    element={<Notifications />}
                />

                <Route
                    path="*"
                    element={<Navigate to="/dashboard" replace />}
                />
            </Routes>
        </Layout>
    )
}

function App() {
    return (
        <Router>
            <Routes>
                <Route
                    path="/"
                    element={<AuthRedirect />}
                />
                <Route
                    path="/chat/:matchId"
                    element={<ChatPage />}
                />

                <Route
                    path="/register"
                    element={<Registration />}
                />

                <Route
                    path="/*"
                    element={
                        <ProtectedRoute>
                            <AppRoutes />
                        </ProtectedRoute>
                    }
                />
            </Routes>
        </Router>
    )
}

export default App
