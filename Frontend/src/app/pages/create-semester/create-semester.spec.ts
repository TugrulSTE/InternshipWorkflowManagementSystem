import { ComponentFixture, TestBed } from '@angular/core/testing';

import { CreateSemester } from './create-semester';

describe('CreateSemester', () => {
  let component: CreateSemester;
  let fixture: ComponentFixture<CreateSemester>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CreateSemester],
    }).compileComponents();

    fixture = TestBed.createComponent(CreateSemester);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
