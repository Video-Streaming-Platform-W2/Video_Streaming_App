import { FolderPlus } from 'lucide-react'
import { useEffect, useState } from 'react'
import { toast } from 'react-toastify'
import EmptyState from '../../components/EmptyState'
import Loading from '../../components/Loading'
import StatusBadge from '../../components/StatusBadge'
import { createCategory, getAdminCategories, updateCategoryStatus } from '../../services/admin'
import { showErrorToast } from '../../services/api'

export default function AdminCategories() {
  const [items, setItems] = useState([])
  const [form, setForm] = useState({ categoryName: '', description: '' })
  const [loading, setLoading] = useState(true)
  async function load() { setLoading(true); try { setItems(await getAdminCategories()) } catch (error) { showErrorToast(error) } finally { setLoading(false) } }
  useEffect(() => { load() }, [])
  async function create(event) { event.preventDefault(); if (!form.categoryName.trim()) return toast.error('Category name is required'); try { await createCategory(form); toast.success('Category created'); setForm({ categoryName: '', description: '' }); await load() } catch (error) { showErrorToast(error) } }
  async function toggle(item) { const status = item.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'; try { await updateCategoryStatus(item.categoryId, status); toast.success(`Category ${status.toLowerCase()}`); await load() } catch (error) { showErrorToast(error) } }
  return <div><div className="admin-heading"><div><p className="eyebrow">Catalogue structure</p><h1>Categories</h1></div></div><form className="inline-create-form" onSubmit={create}><div><FolderPlus size={20} /><strong>New category</strong></div><input value={form.categoryName} onChange={(e) => setForm({ ...form, categoryName: e.target.value })} placeholder="Category name" /><input value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} placeholder="Description" /><button className="button primary">Create</button></form>{loading ? <Loading /> : items.length ? <div className="data-table-wrap"><table className="data-table"><thead><tr><th>ID</th><th>Name</th><th>Description</th><th>Status</th><th /></tr></thead><tbody>{items.map((item) => <tr key={item.categoryId}><td>#{item.categoryId}</td><td><strong>{item.categoryName}</strong></td><td>{item.description || '—'}</td><td><StatusBadge value={item.status} /></td><td><button className="button subtle compact" onClick={() => toggle(item)}>{item.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}</button></td></tr>)}</tbody></table></div> : <EmptyState title="No categories" />}</div>
}
