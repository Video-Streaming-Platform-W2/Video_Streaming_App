import { Pencil, Plus, X } from 'lucide-react'
import { useEffect, useState } from 'react'
import { toast } from 'react-toastify'
import EmptyState from '../../components/EmptyState'
import Loading from '../../components/Loading'
import StatusBadge from '../../components/StatusBadge'
import { createPlan, getAdminPlans, updatePlan, updatePlanStatus } from '../../services/admin'
import { showErrorToast } from '../../services/api'
import { enums } from '../../services/config'

const emptyPlan = {
  planName: '', description: '', price: '', durationDays: 30, maxScreens: 1,
  videoQuality: 'HD', allowedVideoLevels: ['FREE'],
}

export default function AdminPlans() {
  const [items, setItems] = useState([])
  const [form, setForm] = useState(emptyPlan)
  const [editingId, setEditingId] = useState(null)
  const [loading, setLoading] = useState(true)

  async function load() {
    setLoading(true)
    try { setItems(await getAdminPlans()) }
    catch (error) { showErrorToast(error) }
    finally { setLoading(false) }
  }

  useEffect(() => { load() }, [])

  function toggleLevel(level) {
    const selected = form.allowedVideoLevels.includes(level)
      ? form.allowedVideoLevels.filter((value) => value !== level)
      : [...form.allowedVideoLevels, level]
    setForm({ ...form, allowedVideoLevels: selected })
  }

  function edit(item) {
    setEditingId(item.planId)
    setForm({
      planName: item.planName || '', description: item.description || '', price: item.price,
      durationDays: item.durationDays, maxScreens: item.maxScreens,
      videoQuality: item.videoQuality || 'HD', allowedVideoLevels: item.allowedVideoLevels || ['FREE'],
    })
  }

  function resetForm() {
    setEditingId(null)
    setForm(emptyPlan)
  }

  async function save(event) {
    event.preventDefault()
    if (!form.allowedVideoLevels.length) return toast.error('Select at least one video access permission')
    const body = {
      ...form, price: Number(form.price), durationDays: Number(form.durationDays),
      maxScreens: Number(form.maxScreens),
    }
    try {
      if (editingId) await updatePlan(editingId, body)
      else await createPlan(body)
      toast.success(editingId ? 'Plan updated' : 'Plan created')
      resetForm()
      await load()
    } catch (error) { showErrorToast(error) }
  }

  async function toggle(item) {
    try {
      await updatePlanStatus(item.planId, item.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE')
      toast.success('Plan status updated')
      await load()
    } catch (error) { showErrorToast(error) }
  }

  return <div>
    <div className="admin-heading"><div><p className="eyebrow">Membership options</p><h1>Subscription plans</h1></div></div>
    <form className="form-section plan-editor" onSubmit={save}>
      <div className="form-title">{editingId ? <Pencil size={20} /> : <Plus size={20} />}<div><h2>{editingId ? 'Edit plan' : 'New plan'}</h2><p>Configure billing, screens, quality and video permissions.</p></div></div>
      <div className="form-grid two">
        <label>Plan name<input required value={form.planName} onChange={(e) => setForm({ ...form, planName: e.target.value })} /></label>
        <label>Description<input value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} /></label>
      </div>
      <div className="form-grid four">
        <label>Price<input required type="number" min="0" step="0.01" value={form.price} onChange={(e) => setForm({ ...form, price: e.target.value })} /></label>
        <label>Duration days<input required type="number" min="1" value={form.durationDays} onChange={(e) => setForm({ ...form, durationDays: e.target.value })} /></label>
        <label>Maximum screens<input required type="number" min="1" value={form.maxScreens} onChange={(e) => setForm({ ...form, maxScreens: e.target.value })} /></label>
        <label>Video quality<select value={form.videoQuality} onChange={(e) => setForm({ ...form, videoQuality: e.target.value })}>{enums.videoQualities.map((value) => <option key={value}>{value}</option>)}</select></label>
      </div>
      <fieldset className="access-level-checks"><legend>Video access permissions</legend>{enums.videoAccessLevels.map((level) => <label key={level}><input type="checkbox" checked={form.allowedVideoLevels.includes(level)} onChange={() => toggleLevel(level)} /> {level[0] + level.slice(1).toLowerCase()} videos</label>)}</fieldset>
      <div className="button-row"><button className="button primary">{editingId ? 'Save changes' : 'Create plan'}</button>{editingId && <button type="button" className="button secondary" onClick={resetForm}><X size={16} /> Cancel</button>}</div>
    </form>
    {loading ? <Loading /> : items.length ? <div className="data-table-wrap plan-table-wrap"><table className="data-table plan-table"><thead><tr><th>Plan</th><th>Price</th><th>Duration</th><th>Screens</th><th>Quality</th><th>Video access</th><th>Status</th><th>Actions</th></tr></thead><tbody>{items.map((item) => <tr key={item.planId}><td><strong>{item.planName}</strong><small>{item.description}</small></td><td>Rs {Number(item.price).toLocaleString('en-IN')}</td><td>{item.durationDays} days</td><td>{item.maxScreens}</td><td>{item.videoQuality}</td><td><div className="access-badge-row">{(item.allowedVideoLevels || []).map((level) => <span className={`access-badge ${level.toLowerCase()}`} key={level}>{level}</span>)}</div></td><td><StatusBadge value={item.status} /></td><td className="plan-action-cell"><div className="table-actions plan-actions"><button className="icon-button" onClick={() => edit(item)} title="Edit plan"><Pencil size={16} /></button><button className="button subtle compact" onClick={() => toggle(item)}>{item.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}</button></div></td></tr>)}</tbody></table></div> : <EmptyState title="No plans found" />}
  </div>
}
