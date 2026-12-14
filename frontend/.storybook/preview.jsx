import "../src/index.css";
import "bootstrap/dist/css/bootstrap.css";
import 'react-toastify/dist/ReactToastify.css';

import { library } from '@fortawesome/fontawesome-svg-core';
import { fas } from '@fortawesome/free-solid-svg-icons'; // All solid icons
import { fab } from '@fortawesome/free-brands-svg-icons'; // All brand icons
import { far } from '@fortawesome/free-regular-svg-icons'; // All regular icons

import { setupWorker } from 'msw/browser'
import { mswLoader } from 'msw-storybook-addon/csf3'

import { QueryClient, QueryClientProvider } from "react-query";
import { MemoryRouter, useLocation } from "react-router-dom";
import { ToastContainer, toast } from "react-toastify";
import { useEffect, useState } from "react";

// Add all icons from the imported styles to the library
library.add(fas, fab, far);

// For conditional decorators trick, see: https://github.com/storybookjs/storybook/issues/23237#issuecomment-1611351405 
// Decorators are applied in order; the innermost decorator is applied first.
// Here, if suppressMemoryRouter is true, then the MemoryRouter decorator is not applied,
// and we don't use the useLocation hook to show a toast message when navigate is called.

export const decorators = [
  (Story, Context) => {
    if (Context.args?.suppressMemoryRouter) {
      return <Story />;
    } else {
      const location = useLocation();
      useEffect(() => {
        if (location.pathname !== "/") {
          toast("Would navigate to: " + location.pathname);
        }
      }, [location]);
      return <Story />;
    }
  },
  (Story) => {
    return (<>
      <ToastContainer />
      <Story />
    </>
    );
  },
  (Story, Context) => (
    Context.args?.suppressMemoryRouter ?
      <Story /> :
      <MemoryRouter><Story /></MemoryRouter>
  ),
  (Story) => {
    // Each story gets its own QueryClient. Storybook does not reload the page when you move from
    // one story to another, so with a single shared client, a story could show data that was
    // cached by the story before it.
    const [queryClient] = useState(() => new QueryClient());
    return (
      <QueryClientProvider client={queryClient}>
        <Story />
      </QueryClientProvider>
    );
  },
];


/** @type { import('@storybook/react-webpack5').Preview } */
const preview = {
  parameters: {
    controls: {
      matchers: {
        color: /(background|color)$/i,
        date: /Date$/i,
      },
    },
  },
  // The address of the service worker is relative, because on GitHub Pages the Storybook is in
  // a subfolder of the site. By default it is loaded from the root of the site, and then no
  // story works there.
  loaders: [
    mswLoader(async () => {
      const worker = setupWorker();
      await worker.start({
        onUnhandledRequest: "bypass",
        serviceWorker: { url: "./mockServiceWorker.js" },
      });
      return worker;
    }),
  ],
};


export default preview;
