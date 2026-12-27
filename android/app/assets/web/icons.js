'use strict';
const paths={
 replay:'M3.3 4.4V9H8M3.6 8.7A9 9 0 1 1 3.65 15.4M10.5 9l5 3-5 3z',
 menu:'M3.5 8h17M3.5 15.8h11.8',
 new:'M13 4H6c-1.8 0-3 1.2-3 3v11c0 1.8 1.2 3 3 3h11c1.8 0 3-1.2 3-3v-7M9 15l1-4L18.7 2.3a1.5 1.5 0 0 1 2.1 0l.9.9a1.5 1.5 0 0 1 0 2.1L13 14zM17 4l3 3',
 down:'M5.5 9l6.5 6.5L18.5 9', arrow:'M9 5l7 7-7 7', back:'M15 5l-7 7 7 7', lower:'M12 4v16M5 13l7 7 7-7',
 voice:'M3.5 10v4M7.7 6.7v10.6M12 3v18M16.3 6v12M20.5 9v6',
 mic:'M8.5 5.5a3.5 3.5 0 1 1 7 0v6a3.5 3.5 0 1 1-7 0zM5 10.5v1a7 7 0 0 0 14 0v-1M12 18.5V22',
 plus:'M4 12h16M12 4v16', send:'M12 20V4M5 11l7-7 7 7', stop:'M7 5h10a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2Z',
 reason:'M9 18h6m-5 3h4M8.5 15c0-2-3.5-3-3.5-7a7 6.5 0 1 1 14 0c0 4-3.5 5-3.5 7M9.3 8A3.2 3.2 0 0 1 12 5.3',
 web:'M21.5 12a9.5 9.5 0 1 1-19 0 9.5 9.5 0 1 1 19 0ZM3 12h18M12 2.5c6 5 6 14 0 19-6-5-6-14 0-19Z',
 radio:'M9.8 12a2.2 2.2 0 1 0 4.4 0 2.2 2.2 0 1 0-4.4 0M7.4 7.4a6.5 6.5 0 0 0 0 9.2M16.6 7.4a6.5 6.5 0 0 1 0 9.2M4.6 4.6a10.5 10.5 0 0 0 0 14.8M19.4 4.6a10.5 10.5 0 0 1 0 14.8',
 gold:'M3 18l3-7h12l3 7zM5.8 11 10 6h10l-2 5M10 6l2.5 5',
 cloud:'M7 20a4 4 0 1 1 0-8 6.1 6.1 0 0 1 12 .9 3.6 3.6 0 0 1-1 7.1ZM3 10a4 4 0 0 1 6-5M6 1v1M1 5l1 1M12 2l-1 1',
 train:'M5 6c0-2.8 2-4 7-4s7 1.2 7 4v9c0 2-1 3-3 3H8c-2 0-3-1-3-3zM5 11h14M8.5 14.5h.1m6.8 0h.1M8 18l-3 4M16 18l3 4M10 5h4',
 close:'M5.5 5.5l13 13M18.5 5.5l-13 13', check:'M4 12.5l5 5 11-11', more:'M5 12h.1M12 12h.1M19 12h.1',
 copy:'M8 10a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2h-9a2 2 0 0 1-2-2zM16 5V4c0-1.3-.7-2-2-2H4c-1.3 0-2 .7-2 2v10c0 1.3.7 2 2 2h1',
 sound:'M3 9h4l5-4v14l-5-4H3ZM16 8a6 6 0 0 1 0 8M19 5a10 10 0 0 1 0 14',
 share:'M12 3v12M7 8l5-5 5 5M5 12H3v7c0 1.3.7 2 2 2h14c1.3 0 2-.7 2-2v-7h-2',
 refresh:'M20.5 10a8.5 8.5 0 0 0-15-3L3 10m0-6v6h6M3.5 14a8.5 8.5 0 0 0 15 3l2.5-3m0 6v-6h-6',
 edit:'M3.5 20.5l1-5L17 3a2 2 0 0 1 3 0l1 1a2 2 0 0 1 0 3L8.5 19.5zM15 5l4 4',
 link:'M9.5 14.5l5-5M8 9l4-4a5 5 0 1 1 7 7l-2 2M16 15l-4 4a5 5 0 1 1-7-7l2-2',
 external:'M13 4h7v7M20 4 10 14M8 5H5a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-3',
 pin:'M16 2l6 6M17 3l-8 5-3-.2L4.5 9l10.4 10.5 1.4-1.4-.3-3.4 5-7.6M10 14l-7 7',
 trash:'M3 6h18M9 6V3h6v3M5 6l1 13c.1 1.3.7 2 2 2h8c1.3 0 1.9-.7 2-2l1-13M10 10v7M14 10v7',
 temp:'M5 6a9 9 0 0 1 4-2.5M12 3a9 9 0 0 1 4 1M19 6a9 9 0 0 1 2 4M21 13a9 9 0 0 1-2 4M16 19a9 9 0 0 1-4 1M9 19.5 4 21l.8-5M3.3 13a9 9 0 0 1 .2-4',
 settings:'M10 2.7h4l.7 2.3 2 .9 2.3-1 2.1 3.6-1.8 1.6v3.8l1.8 1.6-2.1 3.6-2.3-1-2 .9-.7 2.3h-4L9.3 19l-2-.9-2.3 1-2.1-3.6 1.8-1.6v-3.8L2.9 8.5 5 4.9l2.3 1 2-.9zM8.6 12a3.4 3.4 0 1 0 6.8 0 3.4 3.4 0 1 0-6.8 0',
 chart:'M4 20h16M6 15v-4M12 15V4M18 15V8',
 profile:'M8 7a4 4 0 1 1 8 0 4 4 0 1 1-8 0ZM4 21v-2c0-7 16-7 16 0v2',
 appearance:'M2.5 12a9.5 9.5 0 1 1 19 0 9.5 9.5 0 1 1-19 0M12 2.5v19M13 6l3-2M12 10l6.5-5M12 14l8.4-6M12 18l9.3-7M14 20l6.6-5',
 lang:'M2 5h12M8 2v3M5 8c1 3 4 6 6 7M12 5c-1 5-4 9-10 12M12 21l5-12 5 12M14 17h6',
 sliders:'M3 7h4m4 0h10M3 17h9m4 0h5M7 7a2 2 0 1 0 4 0 2 2 0 1 0-4 0M12 17a2 2 0 1 0 4 0 2 2 0 1 0-4 0',
 lock:'M5 11h14v10H5zM8 11V7a4 4 0 1 1 8 0v4M12 15v2',
 info:'M2.5 12a9.5 9.5 0 1 1 19 0 9.5 9.5 0 1 1-19 0M12 11v5M12 7.5h.01',
 key:'M11 7a5 5 0 1 1 3 5l-8 8H3v-4l8.2-8M17 7h.1',
 image:'M3 5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2zM3 17l5-5 4 4 5-6 4 4M7 8a1 1 0 1 0 2 0 1 1 0 1 0-2 0',
 file:'M5 2h9l5 5v15H5zM13 2v6h6M8.5 12h7m-7 4H14',
 history:'M3 11a9 9 0 1 1 .5 4M3 5v6h5M12 7v5l3.5 2',
 flash:'M13.5 2 4 14h7l-1 8L20 10h-7z',
 pro:'M12 2l2.5 7.5L22 12l-7.5 2.5L12 22l-2.5-7.5L2 12l7.5-2.5z',
 play:'M6 4l14 8-14 8z', chat:'M3 6a3 3 0 0 1 3-3h12a3 3 0 0 1 3 3v9a3 3 0 0 1-3 3h-8l-6 4v-5a3 3 0 0 1-1-2z',
 eye:'M2 12c5-9 15-9 20 0-5 9-15 9-20 0ZM9 12a3 3 0 1 0 6 0 3 3 0 1 0-6 0'
};
const svgNS='http://www.w3.org/2000/svg';
function glyph(key){
 const svg=document.createElementNS(svgNS,'svg'), p=document.createElementNS(svgNS,'path');
 svg.setAttribute('viewBox','0 0 24 24');svg.setAttribute('aria-hidden','true');
 svg.setAttribute('fill',key==='stop'?'currentColor':'none');svg.setAttribute('stroke','currentColor');
 svg.setAttribute('stroke-width',key==='more'?'3.4':key==='voice'?'2.4':'1.85');
 svg.setAttribute('stroke-linecap','round');svg.setAttribute('stroke-linejoin','round');
 p.setAttribute('d',paths[key]||paths.info);
 if(key==='arrow'||key==='back')svg.classList.add('flip');
 svg.appendChild(p);return svg;
}
function icon(name){const i=document.createElement('i');i.appendChild(glyph(name));return i;}
