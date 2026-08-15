import { Outlet } from 'react-router-dom'
import Footer from './Footer'
import Navbar from './Navbar'

export default function UserLayout() {
  return <div className="app-shell"><Navbar /><main className="page-main"><Outlet /></main><Footer /></div>
}
