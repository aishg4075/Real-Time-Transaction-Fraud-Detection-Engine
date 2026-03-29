import { useNavigate } from 'react-router-dom'

export default function NotFound() {
  const navigate = useNavigate()

  return (
    <div className="min-h-screen bg-slate-950 flex items-center justify-center p-4">
      <div className="text-center">
        <h1 className="text-7xl font-bold text-slate-700">404</h1>
        <h2 className="mt-4 text-xl font-semibold text-slate-300">Page Not Found</h2>
        <p className="mt-2 text-slate-500">The page you are looking for does not exist.</p>
        <button
          onClick={() => navigate('/dashboard')}
          className="mt-6 inline-flex items-center rounded-lg bg-blue-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-blue-500 transition-colors cursor-pointer"
        >
          Go to Dashboard
        </button>
      </div>
    </div>
  )
}
