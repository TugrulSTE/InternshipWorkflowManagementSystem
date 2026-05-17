import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SupervisorEvaluate } from './supervisor-evaluate';

describe('SupervisorEvaluate', () => {
  let component: SupervisorEvaluate;
  let fixture: ComponentFixture<SupervisorEvaluate>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SupervisorEvaluate],
    }).compileComponents();

    fixture = TestBed.createComponent(SupervisorEvaluate);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
