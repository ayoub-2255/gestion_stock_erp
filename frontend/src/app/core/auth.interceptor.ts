import { HttpInterceptorFn } from '@angular/common/http';
import { currentAuthToken } from './auth.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const token = currentAuthToken();
  if (!token) return next(req);
  return next(req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }));
};
