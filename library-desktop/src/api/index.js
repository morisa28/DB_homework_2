import request from '../utils/request'

export const health = () => request.get('/health')
export const ready = () => request.get('/ready')
export const login = (data) => request.post('/auth/login', data)
export const me = () => request.get('/auth/me')
export const getBooks = (params) => request.get('/books', { params })
export const getReaders = (params) => request.get('/readers', { params })
export const getBorrowRecords = (params) => request.get('/borrow-records', { params })
export const getAvailableCopies = (params) => request.get('/book-copies/available', { params })
export const createBorrowRecord = (data) => request.post('/borrow-records', data)
export const returnBorrowRecord = (id, data = {}) => request.post(`/borrow-records/${id}/return`, data)
export const renewBorrowRecord = (id, data = {}) => request.post(`/borrow-records/${id}/renew`, data)
export const markBorrowRecordLost = (id, data = {}) => request.post(`/borrow-records/${id}/lost`, data)
