import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiHttpService } from '../../../core/services/api-http.service';
import type { ReportsDashboard } from '../models/reports-dashboard.dto';

@Injectable({ providedIn: 'root' })
export class ReportsService {
  constructor(private api: ApiHttpService) {}

  getDashboard(): Observable<ReportsDashboard> {
    return this.api.request<ReportsDashboard>('GET', '/report/summary');
  }
}
