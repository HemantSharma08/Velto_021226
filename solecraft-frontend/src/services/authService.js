import axiosClient from '../api/axiosClient';

export const authService = {
  forgotPassword: (email) => axiosClient.post('/auth/forgot-password', { email }).then((r) => r.data),
  resetPassword: (token, newPassword) =>
    axiosClient.post('/auth/reset-password', { token, newPassword }).then((r) => r.data),
};
