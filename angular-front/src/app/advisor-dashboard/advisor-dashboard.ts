
import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

import {
  CreditRequest,
  CreditRequestStatus
} from '../model/credit-request.model';

import { CreditRequestService } from '../services/credit-request.service';

@Component({
  selector: 'app-advisor-dashboard',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './advisor-dashboard.html',
  styleUrl: './advisor-dashboard.css'
})
export class AdvisorDashboard implements OnInit {

  private creditService = inject(CreditRequestService);

  requests: CreditRequest[] = [];
  filteredRequests: CreditRequest[] = [];

  readonly Status = CreditRequestStatus;

  isLoading = false;
  errorMessage = '';
  successMessage = '';

  startDate = '';
  endDate = '';

  selectedRequest: CreditRequest | null = null;
  decisionReason = '';

  ngOnInit(): void {
    this.loadRequests();
  }

  loadRequests(): void {
    this.isLoading = true;
    this.errorMessage = '';

    this.creditService.getAllRequests().subscribe({
      next: requests => {
        this.requests = requests;
        this.applyFilter();
        this.isLoading = false;
      },
      error: err => {
        this.errorMessage =
          err.error?.message || 'Impossible de charger les demandes.';
        this.isLoading = false;
      }
    });
  }

  applyFilter(): void {
    this.filteredRequests = this.requests.filter(request => {
      const submitted = new Date(request.submittedAt);

      if (this.startDate) {
        const start = new Date(`${this.startDate}T00:00:00`);
        if (submitted < start) return false;
      }

      if (this.endDate) {
        const end = new Date(`${this.endDate}T23:59:59.999`);
        if (submitted > end) return false;
      }

      return true;
    });
  }

  get pendingCount(): number {
    return this.filteredRequests.filter(
      r => r.status === CreditRequestStatus.PENDING
    ).length;
  }

  get acceptedCount(): number {
    return this.filteredRequests.filter(
      r => r.status === CreditRequestStatus.ACCEPTED
    ).length;
  }

  get rejectedCount(): number {
    return this.filteredRequests.filter(
      r => r.status === CreditRequestStatus.REJECTED
    ).length;
  }

  get averageProcessingTime(): number | null {
    const processed = this.filteredRequests.filter(
      r => r.decisionAt &&
        (r.status === CreditRequestStatus.ACCEPTED ||
          r.status === CreditRequestStatus.REJECTED)
    );

    if (processed.length === 0) return null;

    const totalHours = processed.reduce((total, request) => {
      const submitted = new Date(request.submittedAt).getTime();
      const decided = new Date(request.decisionAt!).getTime();

      return total + (decided - submitted) / (1000 * 60 * 60);
    }, 0);

    return totalHours / processed.length;
  }

  openDecision(request: CreditRequest): void {
    this.selectedRequest = request;
    this.decisionReason = '';
    this.errorMessage = '';
    this.successMessage = '';
  }

  closeDecision(): void {
    this.selectedRequest = null;
    this.decisionReason = '';
  }

  processDecision(decision: CreditRequestStatus): void {
    if (!this.selectedRequest) return;

    if (decision === CreditRequestStatus.REJECTED &&
      !this.decisionReason.trim()) {
      this.errorMessage = 'Le motif du rejet est obligatoire.';
      return;
    }

    const reference = this.selectedRequest.reference;
    const reason = this.decisionReason.trim() || undefined;

    this.creditService.processDecision(
      reference,
      decision,
      reason
    ).subscribe({
      next: () => {
        this.successMessage = decision === CreditRequestStatus.ACCEPTED
          ? 'Demande acceptée avec succès.'
          : 'Demande rejetée avec succès.';

        this.closeDecision();
        this.loadRequests();
      },
      error: err => {
        this.errorMessage =
          err.error?.message || 'Impossible de traiter cette demande.';
      }
    });
  }
}
