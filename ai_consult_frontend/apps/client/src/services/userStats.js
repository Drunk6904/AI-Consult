import axios from 'axios'

const API_BASE_URL = '/api/v1/users'

const getStats = async () => {
    const response = await axios.get(`${API_BASE_URL}/stats`)
    return response.data
}

export const userStatsApi = {
    getStats
}
