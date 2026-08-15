import { Navigate, Route, Routes } from 'react-router-dom'
import { ToastContainer } from 'react-toastify'
import AdminLayout from './components/AdminLayout'
import { AdminRoute, ProfileRoute, ProtectedRoute, UserRoute } from './components/ProtectedRoute'
import UserLayout from './components/UserLayout'
import Loading from './components/Loading'
import { useAuth } from './context/AuthContext'
import { useProfile } from './context/ProfileContext'
import { useTheme } from './context/ThemeContext'
import Account from './pages/Account'
import Browse from './pages/Browse'
import ContinueWatching from './pages/ContinueWatching'
import Home from './pages/Home'
import Login from './pages/Login'
import MySubscriptions from './pages/MySubscriptions'
import Notifications from './pages/Notifications'
import Payments from './pages/Payments'
import Player from './pages/Player'
import ProfileForm from './pages/ProfileForm'
import Profiles from './pages/Profiles'
import Register from './pages/Register'
import Search from './pages/Search'
import SearchHistory from './pages/SearchHistory'
import StreamingSessions from './pages/StreamingSessions'
import SubscriptionPlans from './pages/SubscriptionPlans'
import PlanDetails from './pages/PlanDetails'
import VideoDetails from './pages/VideoDetails'
import Watchlist from './pages/Watchlist'
import AddVideo from './pages/admin/AddVideo'
import AdminCategories from './pages/admin/AdminCategories'
import AdminHome from './pages/admin/AdminHome'
import AdminPayments from './pages/admin/AdminPayments'
import AdminPlans from './pages/admin/AdminPlans'
import AdminSeries from './pages/admin/AdminSeries'
import AdminStreaming from './pages/admin/AdminStreaming'
import AdminSubscriptions from './pages/admin/AdminSubscriptions'
import AdminUsers from './pages/admin/AdminUsers'
import AdminVideos from './pages/admin/AdminVideos'
import EditVideo from './pages/admin/EditVideo'
import AdminProfile from './pages/admin/AdminProfile'
import AdminVideoPreview from './pages/admin/AdminVideoPreview'

function RootRedirect() {
  const { isAuthenticated, role } = useAuth()
  const { selectedProfile, profilesLoading, profileInitialized } = useProfile()
  if (!isAuthenticated) return <Navigate to="/login" replace />
  if (role === 'ADMIN') return <Navigate to="/admin" replace />
  if (profilesLoading || !profileInitialized) return <Loading label="Restoring your profile" />
  return <Navigate to={selectedProfile ? '/home' : '/profiles'} replace />
}

export default function App() {
  const { isDark } = useTheme()
  return <>
    <Routes>
      <Route path="/" element={<RootRedirect />} />
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route element={<ProtectedRoute />}>
        <Route element={<UserRoute />}>
          <Route path="/profiles" element={<Profiles />} />
          <Route path="/profiles/new" element={<ProfileForm />} />
          <Route path="/profiles/:profileId/edit" element={<ProfileForm />} />
          <Route element={<ProfileRoute />}>
            <Route element={<UserLayout />}>
              <Route path="/home" element={<Home />} />
              <Route path="/browse" element={<Browse />} />
              <Route path="/movies" element={<Browse contentType="MOVIE" />} />
              <Route path="/series" element={<Browse contentType="WEB_SERIES" />} />
              <Route path="/categories" element={<Browse categoriesMode />} />
              <Route path="/search" element={<Search />} />
              <Route path="/video/:videoId" element={<VideoDetails />} />
              <Route path="/watchlist" element={<Watchlist />} />
              <Route path="/continue-watching" element={<ContinueWatching />} />
              <Route path="/search-history" element={<SearchHistory />} />
              <Route path="/subscriptions" element={<SubscriptionPlans />} />
              <Route path="/subscriptions/:planId" element={<PlanDetails />} />
              <Route path="/my-subscriptions" element={<MySubscriptions />} />
              <Route path="/payments" element={<Payments />} />
              <Route path="/notifications" element={<Notifications />} />
              <Route path="/streaming-sessions" element={<StreamingSessions />} />
              <Route path="/account" element={<Account />} />
            </Route>
            <Route path="/watch/:videoId" element={<Player />} />
          </Route>
        </Route>
        <Route element={<AdminRoute />}>
          <Route path="/admin" element={<AdminLayout />}>
            <Route index element={<AdminHome />} />
            <Route path="videos" element={<AdminVideos />} />
            <Route path="videos/add" element={<AddVideo />} />
            <Route path="videos/:videoId/edit" element={<EditVideo />} />
            <Route path="videos/:videoId/preview" element={<AdminVideoPreview />} />
            <Route path="videos/:videoId/reviews" element={<VideoDetails />} />
            <Route path="categories" element={<AdminCategories />} />
            <Route path="series" element={<AdminSeries />} />
            <Route path="plans" element={<AdminPlans />} />
            <Route path="users" element={<AdminUsers />} />
            <Route path="subscriptions" element={<AdminSubscriptions />} />
            <Route path="payments" element={<AdminPayments />} />
            <Route path="streaming" element={<AdminStreaming />} />
            <Route path="profile" element={<AdminProfile />} />
          </Route>
        </Route>
      </Route>
      <Route path="*" element={<RootRedirect />} />
    </Routes>
    <ToastContainer position="bottom-right" theme={isDark ? 'dark' : 'light'} autoClose={3500} />
  </>
}
