import{n as e}from"./rolldown-runtime-DkW27tQK.js";import{t}from"./react-B6tGW3fj.js";import{t as n}from"./jsx-runtime-ATHzeHXA.js";import{n as r,t as i}from"./PersonalScheduleEvent-1NzT1p8I.js";var a,o,s,c,l,u,d,f,p,m,h;function g(){return(g=e((()=>{t(),r(),a=n(),o={id:`sample-event-1`,title:`CS 156`,description:`Lecture with Professor Conrad`,day:`Monday`,startTime:`2:00 PM`,endTime:`3:15 PM`,actions:[{text:`More Info`,variant:`info`,callback:()=>{alert(`More Info Clicked!`)}},{text:`Edit Event`,variant:`primary`,callback:()=>{alert(`Edit Event Clicked!`)}}]},s={...o,id:`sample-short-event`,endTime:`2:30 PM`,actions:[]},c={...o,id:`sample-vshort-event`,endTime:`2:15 PM`,actions:[]},l={title:`components/PersonalSchedules/PersonalScheduleEvent`,component:i,argTypes:{eventColor:{control:`color`},borderColor:{control:`color`}}},u=e=>(0,a.jsx)(`div`,{style:{position:`relative`,height:`200px`,width:`150px`},children:(0,a.jsx)(i,{...e})}),d=u.bind({}),d.args={event:o,eventColor:`#d1ecf1`,borderColor:`#bee5eb`},f=u.bind({}),f.args={event:s,eventColor:`#ffeeba`,borderColor:`#ffdf7e`},p=u.bind({}),p.args={event:c,eventColor:`#f5c6cb`,borderColor:`#ed969e`},m=u.bind({}),m.args={event:{...o,id:`event-no-actions`,actions:[]},eventColor:`#d4edda`,borderColor:`#c3e6cb`},h=[`Default`,`ShortEvent`,`VeryShortEvent`,`NoActions`],d.parameters={...d.parameters,docs:{...d.parameters?.docs,source:{originalSource:`args => {
  return <div style={{
    position: "relative",
    height: "200px",
    width: "150px"
  }}>
      {/* Position relative is important for absolute positioning of event */}
      <PersonalScheduleEvent {...args} />
    </div>;
}`,...d.parameters?.docs?.source}}},f.parameters={...f.parameters,docs:{...f.parameters?.docs,source:{originalSource:`args => {
  return <div style={{
    position: "relative",
    height: "200px",
    width: "150px"
  }}>
      {/* Position relative is important for absolute positioning of event */}
      <PersonalScheduleEvent {...args} />
    </div>;
}`,...f.parameters?.docs?.source}}},p.parameters={...p.parameters,docs:{...p.parameters?.docs,source:{originalSource:`args => {
  return <div style={{
    position: "relative",
    height: "200px",
    width: "150px"
  }}>
      {/* Position relative is important for absolute positioning of event */}
      <PersonalScheduleEvent {...args} />
    </div>;
}`,...p.parameters?.docs?.source}}},m.parameters={...m.parameters,docs:{...m.parameters?.docs,source:{originalSource:`args => {
  return <div style={{
    position: "relative",
    height: "200px",
    width: "150px"
  }}>
      {/* Position relative is important for absolute positioning of event */}
      <PersonalScheduleEvent {...args} />
    </div>;
}`,...m.parameters?.docs?.source}}}})))()}g();export{d as Default,m as NoActions,f as ShortEvent,p as VeryShortEvent,h as __namedExportsOrder,l as default};