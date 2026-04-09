import { TestBed } from '@angular/core/testing';

import { Semester } from './semester';

describe('Semester', () => {
  let service: Semester;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(Semester);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
