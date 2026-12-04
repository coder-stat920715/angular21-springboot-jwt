import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { EmployeeService } from '../../core/services/employee.service';
import { AuthService } from '../../core/services/auth.service';
import { Employee } from '../../models/auth.model';

@Component({
  selector: 'app-employees',
  standalone: true,
  templateUrl: './employee.component.html'
})
export class EmployeeComponent implements OnInit {
  employees: Employee[] = [];
  errorMessage = '';
  loading = true;

  constructor(
    private readonly employeeService: EmployeeService,
    private readonly authService: AuthService,
    private readonly router: Router
  ) {}

  ngOnInit(): void {
    this.employeeService.getEmployees().subscribe({
      next: data => {
        this.employees = data;
        this.loading = false;
      },
      error: error => {
        this.loading = false;
        this.errorMessage = error.status === 401
          ? 'Your session is not valid. Please sign in again.'
          : 'Unable to load employees. Please try again.';
      }
    });
  }

  logout(): void {
    this.authService.logout();
    void this.router.navigate(['/login']);
  }
}
