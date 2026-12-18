import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { App } from './app/app';

bootstrapApplication(App, appConfig).catch((error) => {
  console.error(error);
  const message = document.createElement('p');
  message.textContent = 'AutismCare could not start. Please check your connection and try again.';
  const button = document.createElement('button');
  button.textContent = 'Reload';
  button.onclick = () => location.reload();
  document.body.replaceChildren(message, button);
});
