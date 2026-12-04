import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { Subject, of, throwError } from 'rxjs';

import { Topic } from '../../../../core/models/topic.model';
import { TopicService } from '../../../../core/services/topic.service';
import { TopicListComponent } from './topic-list.component';

const topics: Topic[] = [
  { id: 1, name: 'Java', description: 'La JVM', subscribed: false },
  { id: 2, name: 'Angular', description: 'Le front', subscribed: true },
];

describe('TopicListComponent', () => {
  let fixture: ComponentFixture<TopicListComponent>;
  let el: HTMLElement;
  const topicService = { getAll: jest.fn(), subscribe: jest.fn() };

  async function create(): Promise<void> {
    await TestBed.configureTestingModule({
      imports: [TopicListComponent],
      providers: [{ provide: TopicService, useValue: topicService }],
    }).compileComponents();
    fixture = TestBed.createComponent(TopicListComponent);
    el = fixture.nativeElement;
    fixture.detectChanges();
  }

  const buttons = () => el.querySelectorAll<HTMLButtonElement>('.topic button');

  beforeEach(() => jest.clearAllMocks());

  it('lists every topic with "S’abonner" or a disabled "Déjà abonné"', async () => {
    topicService.getAll.mockReturnValue(of(topics));
    await create();

    expect(el.querySelectorAll('.topic h2')[0].textContent).toBe('Java');
    expect(el.querySelectorAll('.topic p')[0].textContent).toBe('La JVM');
    expect(buttons()[0].textContent?.trim()).toBe('S’abonner');
    expect(buttons()[0].disabled).toBe(false);
    expect(buttons()[1].textContent?.trim()).toBe('Déjà abonné');
    expect(buttons()[1].disabled).toBe(true);
  });

  it('subscribes, then disables the button and shows "Déjà abonné"', async () => {
    topicService.getAll.mockReturnValue(of(topics));
    const answer = new Subject<void>();
    topicService.subscribe.mockReturnValue(answer);
    await create();

    buttons()[0].click();
    fixture.detectChanges();
    expect(topicService.subscribe).toHaveBeenCalledWith(1);
    expect(buttons()[0].disabled).toBe(true); // no double click while pending

    answer.next();
    answer.complete();
    fixture.detectChanges();
    expect(buttons()[0].textContent?.trim()).toBe('Déjà abonné');
    expect(buttons()[0].disabled).toBe(true);
  });

  it('shows the error and re-enables the button when the subscription fails', async () => {
    topicService.getAll.mockReturnValue(of(topics));
    topicService.subscribe.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 404, error: { detail: 'Thème introuvable' } })),
    );
    await create();

    buttons()[0].click();
    fixture.detectChanges();

    expect(el.querySelector('.form-error')?.textContent).toContain('Thème introuvable');
    expect(buttons()[0].textContent?.trim()).toBe('S’abonner');
    expect(buttons()[0].disabled).toBe(false);
  });

  it('ignores a click forced on a disabled button (already subscribed or pending)', async () => {
    topicService.getAll.mockReturnValue(of(topics));
    topicService.subscribe.mockReturnValue(new Subject<void>());
    await create();
    // triggerEventHandler bypasses the disabled attribute and calls the handler directly.
    const handlers = fixture.debugElement.queryAll(By.css('.topic button'));

    handlers[1].triggerEventHandler('click'); // "Déjà abonné"
    expect(topicService.subscribe).not.toHaveBeenCalled();

    handlers[0].triggerEventHandler('click');
    handlers[0].triggerEventHandler('click'); // still pending
    expect(topicService.subscribe).toHaveBeenCalledTimes(1);
  });

  it('shows an error when the topics cannot be loaded', async () => {
    topicService.getAll.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 500 })));
    await create();

    expect(el.querySelector('.form-error')?.textContent).toContain('Impossible de charger les thèmes.');
  });
});
